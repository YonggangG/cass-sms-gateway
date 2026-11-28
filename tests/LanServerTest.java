package com.yuanbao.casssms;

import java.net.ServerSocket;
import java.net.Socket;
import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

public class LanServerTest {
    private static void await(BooleanSupplier condition, String label) throws Exception {
        long until = System.nanoTime() + 3_000_000_000L;
        while (!condition.getAsBoolean() && System.nanoTime() < until) Thread.sleep(10);
        if (!condition.getAsBoolean()) throw new AssertionError(label);
    }

    private static void ping(int port) throws Exception {
        try (Socket socket = new Socket("127.0.0.1", port)) {
            socket.setSoTimeout(1000);
            if (socket.getInputStream().read() != 42) throw new AssertionError("response");
        }
    }

    public static void main(String[] args) throws Exception {
        AtomicInteger errors = new AtomicInteger();
        ServerSocket occupied = new ServerSocket(0);
        int port = occupied.getLocalPort();
        LanServer server = new LanServer(port, 40, socket -> {
            try { socket.getOutputStream().write(42); }
            catch (Exception e) { throw new RuntimeException(e); }
        }, e -> errors.incrementAndGet());
        try {
            server.start();
            server.start(); // idempotent; no second accept thread
            await(() -> errors.get() >= 2, "bind failures retry");
            if (server.isListening()) throw new AssertionError("false running state");
            occupied.close();
            await(server::isListening, "recovers when port becomes available");
            ping(port);

            Field field = LanServer.class.getDeclaredField("listener");
            field.setAccessible(true);
            ((ServerSocket) field.get(server)).close(); // inject listener interruption
            await(() -> errors.get() >= 3 && server.isListening(), "interrupted listener restarts");
            ping(port);
        } finally {
            occupied.close();
            server.close();
        }
        Thread.sleep(150);
        if (server.isListening()) throw new AssertionError("manual stop restarted");
        try (ServerSocket reclaimed = new ServerSocket()) {
            reclaimed.setReuseAddress(true);
            reclaimed.bind(new java.net.InetSocketAddress(port));
        }

        // Closing while binding fails must cancel the retry loop, too.
        try (ServerSocket blocker = new ServerSocket(0)) {
            LanServer retrying = new LanServer(blocker.getLocalPort(), 40, s -> {}, e -> {});
            retrying.start();
            Thread.sleep(60);
            retrying.close();
            Thread.sleep(100);
            if (retrying.isListening()) throw new AssertionError("stop during retry");
        }

        // A waiting client is closed on stop, not left behind by service teardown.
        int clientPort;
        try (ServerSocket free = new ServerSocket(0)) { clientPort = free.getLocalPort(); }
        AtomicInteger entered = new AtomicInteger();
        LanServer waiting = new LanServer(clientPort, 40, s -> {
            entered.incrementAndGet();
            try { s.getInputStream().read(); } catch (Exception ignored) {}
        }, e -> {});
        try {
            waiting.start();
            await(waiting::isListening, "waiting listener starts");
            try (Socket client = new Socket("127.0.0.1", clientPort)) {
                client.setSoTimeout(1000);
                await(() -> entered.get() == 1, "handler started");
                waiting.close();
                if (client.getInputStream().read() != -1) throw new AssertionError("client leaked");
            }
        } finally { waiting.close(); }
        System.out.println("PASS: bind retry, listener recovery, idempotent start, manual stop, stop during retry, client cleanup");
    }
}
