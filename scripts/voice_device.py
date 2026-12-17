"""Check the integrated APK on a clean emulator, with no standalone assistant."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

import uiautomator2 as u2
device = u2.connect()
device.jsonrpc.setConfigurator({"waitForIdleTimeout": 0, "waitForSelectorTimeout": 0})
pkg = "com.shihab.diplay.voice"
main = pkg + "/com.shilapi.xcertplay.DiPlayActivity"

def adb(*args):
    return subprocess.check_output(["adb", "shell", *map(str, args)], text=True)

def dump(name):
    time.sleep(1)
    raw = device.dump_hierarchy()
    device.screenshot(name + ".png")
    Path(name + ".xml").write_text(raw, encoding="utf8")
    print(name, re.findall('text="([^"]+)"',raw)[:20], flush=True)
    return ET.fromstring(raw)

def tap(needle, name):
    for attempt in range(5):
        nodes=list(dump(name).iter())
        modal = next((e for e in nodes if e.get("text") in ("GOT IT","Got it","OK","ALLOW")),None)
        if modal is not None:
            x,y,u,v = map(int,re.findall(r"\d+",modal.get("bounds")))
            adb("input","tap",(x+u)//2,(y+v)//2)
            continue
        for node in nodes:
            if needle in node.get("text", "") and node.get("clickable") == "true":
                x,y,u,v = map(int,re.findall(r"\d+",node.get("bounds")))
                adb("input","tap",(x+u)//2,(y+v)//2)
                return
        adb("input","swipe",500,1450,500,530,450)
    raise AssertionError(needle)

def launch():
    print(adb("am","start","-W","-n",main,"--es","page","home"))
    time.sleep(5)

adb("settings","put","secure","immersive_mode_confirmations","confirmed")
launch()
tap("语音设置","home")
tap("开始离线监听","voice")
time.sleep(10)
assert any("正在离线监听" in n.get("text","") for n in dump("listening").iter())
tap("停止监听","stop")
tap("后台唤醒","background")
tap("开启本次监听","confirm")
time.sleep(8)
adb("input","keyevent","HOME")
time.sleep(3)
state=adb("dumpsys","activity","services",pkg)
assert "VoiceWakeService" in state and "isForeground=true" in state, state[:1500]
launch()
if not any("后台监听中" in n.get("text","") for n in dump("return").iter()):
    tap("语音设置","return_home")
assert any("后台监听中" in n.get("text","") for n in dump("active").iter())
tap("停止监听","stopwake")
time.sleep(2)
state = adb("dumpsys","activity","services",pkg)
assert "VoiceWakeService" not in state, state[:1500]
tap("冷启动时自动监听","auto")
time.sleep(1)
adb("am","force-stop",pkg)
adb("am","start","-W","-n",main,"-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER")
time.sleep(12)
assert any("正在离线监听" in n.get("text","") for n in dump("restart").iter())
print("Integrated wake service and automatic start passed")

tap("停止监听", "before_pip")
if "android.software.picture_in_picture" in adb("pm", "list", "features"):
    tap("小窗待命", "pip_control")
    time.sleep(5)
    dump("pip")
    state = adb("dumpsys", "activity", "activities")
    assert re.search(r"(mode=pinned|windowingMode=pinned|mWindowingMode=2)", state, re.I), state[:1800]
    print("Picture-in-picture passed")
