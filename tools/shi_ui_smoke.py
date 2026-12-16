"""On a fresh, disposable emulator run seed with 0.6.0 and verify after upgrading to 0.7.0."""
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
    raise AssertionError(f"Missing element: {label}")


adb("shell", "am", "force-stop", "io.github.huig7.shi")
adb("shell", "am", "start", "-W", "-n", "io.github.huig7.shi/.MainActivity")
if stage == "seed":
    find("开始记录")
    time.sleep(5)  # Allow daily arrival to finish.
    find("记录第一段时间")
    find("工作")
    find("沟通")
    find("保存")
    find("已保存", False)
else:
    time.sleep(5)
    find("记录这段时间")
    find("未选择", False)
    find("工作")
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    find("放弃修改")
    find("统计")
    find("周")
    find("分类用时", False)
    find("计划")
    find("新建分类", False)
    find("记录")
    find("搜索记录")
    find("找到 1 条记录", False)
    find("周")
    find("日期 ↓")
    find("时长 ↓", False)
    find("全部时间")
    find("沟通")
    find("编辑记录", False)
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    find("找到 1 条记录", False)
print("OK", stage)
