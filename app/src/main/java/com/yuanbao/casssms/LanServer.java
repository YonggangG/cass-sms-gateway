package com.yuanbao.casssms;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** One accept thread owns binding/retry; close ends retries and all client work. */
final class LanServer implements AutoCloseable {
    private final int port;
    private final long retryMs;
    private final Consumer<Socket> handler;
    private final Consumer<Exception> error;
    private final Set<Socket> clients = ConcurrentHashMap.newKeySet();
    private final ThreadPoolExecutor workers = new ThreadPoolExecutor(
            0, 16, 30, TimeUnit.SECONDS, new SynchronousQueue<>());
    private volatile boolean enabled;
    private volatile ServerSocket listener;
    private Thread acceptThread;

    LanServer(int port, long retryMs, Consumer<Socket> handler, Consumer<Exception> error) {
        this.port = port;
        this.retryMs = retryMs;
        this.handler = handler;
        this.error = error;
    }

    synchronized void start() {
        if (enabled) return;
        enabled = true;
        acceptThread = new Thread(this::listen, "cass-lan-listener");
        acceptThread.start();
    }

    boolean isListening() {
        ServerSocket socket = listener;
        return enabled && socket != null && socket.isBound() && !socket.isClosed();
    }

    private void listen() {
        while (enabled) {
            try (ServerSocket socket = new ServerSocket()) {
                listener = socket;
                socket.setReuseAddress(true);
                socket.bind(new InetSocketAddress(port));
                while (enabled) {
                    Socket client = socket.accept();
                    clients.add(client);
                    try {
                        if (!enabled) { closeClient(client); break; }
                        client.setSoTimeout(15000);
                        workers.execute(() -> {
                            try { handler.accept(client); }
                            finally { closeClient(client); }
                        });
                    } catch (IOException | RuntimeException e) {
                        closeClient(client);
                        if (enabled) error.accept(e);
                    }
                }
            } catch (IOException | RuntimeException e) {
                if (enabled) error.accept(e);
            } finally {
                listener = null;
            }
            if (enabled) {
                try { Thread.sleep(retryMs); }
                catch (InterruptedException e) { break; }
            }
        }
    }

    private void closeClient(Socket client) {
        clients.remove(client);
        try { client.close(); } catch (IOException ignored) {}
    }

    @Override public synchronized void close() {
        enabled = false;
        if (acceptThread != null) acceptThread.interrupt();
        ServerSocket socket = listener;
        if (socket != null) {
            try { socket.close(); } catch (IOException ignored) {}
        }
        for (Socket client : clients) closeClient(client);
        workers.shutdownNow();
    }
}
