"""Capture the released APK, not a mock UI. Requires a disposable adb emulator."""
import pathlib
import re
import subprocess
import time
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET

OUT = pathlib.Path("capture")
PACKAGE = "com.yuanbao.casssms"


def adb(*args):
    return subprocess.check_output(["adb", *args])


def ui():
    adb("shell", "uiautomator", "dump", "/sdcard/window.xml")
    return ET.fromstring(adb("shell", "cat", "/sdcard/window.xml"))


def tap(label):
    for _ in range(5):
        for node in ui().iter("node"):
            if node.get("text", "").lower() == label.lower():
                x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.attrib["bounds"]))
                adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
                time.sleep(2)
                return
        time.sleep(1)
    raise RuntimeError("UI control not found: " + label)


adb("install", "-r", str(OUT / "cass-sms-gateway-0.1.4-release.apk"))
# Only an empty disposable emulator is used. Never grant/send real SMS here.
adb("shell", "pm", "grant", PACKAGE, "android.permission.POST_NOTIFICATIONS")
adb("shell", "wm", "size", "1080x2400")
adb("shell", "wm", "density", "320")
adb("shell", "settings", "put", "system", "font_scale", "1.0")
adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
adb("shell", "wm", "dismiss-keyguard")
adb("shell", "am", "start", "-W", "-n", PACKAGE + "/.MainActivity")
time.sleep(3)
tap("启动局域网服务")
adb("forward", "tcp:18080", "tcp:8080")
# Auth rejection still proves the actual HTTP listener is serving requests.
for attempt in range(20):
    try:
        urllib.request.urlopen("http://127.0.0.1:18080/api/status", timeout=2)
    except urllib.error.HTTPError as error:
        if error.code == 401:
            break
        raise
    except urllib.error.URLError:
        time.sleep(1)
else:
    raise RuntimeError("LAN HTTP listener did not start")

time.sleep(2)
assert any("局域网服务：已启动" in n.get("text", "") for n in ui().iter("node"))
(OUT / "android-zh-CN.png").write_bytes(adb("exec-out", "screencap", "-p"))
tap("English UI")
(OUT / "android-en.png").write_bytes(adb("exec-out", "screencap", "-p"))
english_ui = ui()
(OUT / "android-en.xml").write_bytes(ET.tostring(english_ui))
assert any("lan service: running" in n.get("text", "").lower() for n in english_ui.iter("node"))
tap("Stop service")
print("Captured Chinese and English runtime UI of v0.1.4; listener verified, no SMS sent.")
