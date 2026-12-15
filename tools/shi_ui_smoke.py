"""Run only on a disposable Android emulator. Pass the emulator serial and seed or verify."""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

serial, stage = sys.argv[1:]
if not re.fullmatch(r"emulator-\d+", serial) or stage not in ("seed", "verify"):
    raise SystemExit("usage: shi_ui_smoke.py emulator-NNNN seed|verify")


def adb(*args):
    return subprocess.check_output(["adb", "-s", serial, *args], timeout=35)


def screen():
    adb("shell", "uiautomator", "dump", "/sdcard/shi-ui.xml")
    return ET.fromstring(adb("exec-out", "cat", "/sdcard/shi-ui.xml"))


def find(label, click=True):
    for _ in range(3):
        nodes = list(screen().iter("node"))
        for node in nodes:
            if node.get("package") != "io.github.huig7.shi":
                continue
            if label in (node.get("text"), node.get("content-desc")):
                if click:
                    x, y, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
                    adb("shell", "input", "tap", str((x+right)//2), str((y+bottom)//2))
                    time.sleep(0.6)
                return
    raise AssertionError((label, [n.get("text") or n.get("content-desc") for n in nodes]))


adb("shell", "am", "force-stop", "io.github.huig7.shi")
adb("shell", "am", "start", "-W", "-n", "io.github.huig7.shi/.MainActivity")
if stage == "seed":
    find("开始记录")
    find("记下刚刚的 30 分钟")
    find("保存")
else:
    find("30 分钟", False)
    find("新建记录")
    find("未选择", False)
    find("到现在")
    find("工作")
    find("取消")
    find("放弃修改")
    find("時計")
    find("周")
    find("分类用时", False)
    find("時記")
    find("搜索备注")
    find("近7天")
    find("找到 1 条记录", False)
    find("日期 ↓")
    find("时长 ↓", False)
    find("沟通")
    find("编辑记录", False)
    find("取消")
    find("找到 1 条记录", False)
print("OK", stage)
