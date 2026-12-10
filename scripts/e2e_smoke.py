#!/usr/bin/env python3
"""端到端冒烟测试（Android 模拟器 / 真机均可）。

流程：全新数据启动 → 动作库选动作 → 训练会话录入一组 → 组间歇倒计时 →
结束会话 → 早餐/饮水/体重/目标录入 → 新建模版文件夹 → 历史校验。
每一步都直接读取应用 SQLite 校验落库，而不是只看 UI。

用法：
    python scripts/e2e_smoke.py [--apk app/build/outputs/apk/debug/app-debug.apk]
前置：adb devices 中至少有一台设备（或先启动模拟器）。
"""
from __future__ import annotations

import argparse
import os
import re
import sqlite3
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET

if sys.stdout.encoding and sys.stdout.encoding.lower() not in ("utf-8", "utf8"):
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    sys.stderr.reconfigure(encoding="utf-8", errors="replace")

PKG = "com.fitness.agent"
DB_REL = "databases/fitness_agent.db"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def resolve_sdk() -> str:
    env = os.environ.get("ANDROID_SDK_ROOT") or os.environ.get("ANDROID_HOME")
    if env:
        return env
    props = os.path.join(ROOT, "local.properties")
    if os.path.exists(props):
        for line in open(props, encoding="utf-8"):
            if line.startswith("sdk.dir="):
                raw = line.split("=", 1)[1].strip()
                return raw.replace("\\\\", "\\").replace("\\:", ":")
    raise SystemExit("找不到 Android SDK，请设置 ANDROID_SDK_ROOT")


SDK = resolve_sdk()
ADB = os.environ.get("ADB", os.path.join(SDK, "platform-tools", "adb.exe"))
DEFAULT_APK = os.path.join(ROOT, "app", "build", "outputs", "apk", "debug", "app-debug.apk")

STEP = 0


def log(msg: str) -> None:
    global STEP
    STEP += 1
    print(f"[{STEP:02d}] {msg}", flush=True)


def adb(*args: str, timeout: int = 90) -> str:
    result = subprocess.run([ADB, *args], capture_output=True, timeout=timeout)
    if result.returncode != 0:
        raise RuntimeError(
            f"adb {' '.join(args)} 失败: "
            f"{result.stderr.decode('utf-8', 'replace')[:400]}"
        )
    return result.stdout.decode("utf-8", "replace")


def adb_bytes(*args: str, timeout: int = 60) -> tuple[int, bytes, bytes]:
    result = subprocess.run([ADB, *args], capture_output=True, timeout=timeout)
    return result.returncode, result.stdout, result.stderr


def sh(*args: str, timeout: int = 60) -> str:
    return adb("shell", *args, timeout=timeout)


class Node:
    def __init__(self, text: str, desc: str, cls: str, bounds: str):
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds or "")
        if not m:
            raise ValueError(bounds)
        self.text = text or ""
        self.desc = desc or ""
        self.cls = cls or ""
        self.x1, self.y1, self.x2, self.y2 = (int(v) for v in m.groups())

    @property
    def center(self) -> tuple[int, int]:
        return ((self.x1 + self.x2) // 2, (self.y1 + self.y2) // 2)

    def __repr__(self) -> str:
        return f"Node({self.text!r}, desc={self.desc!r}, cls={self.cls}, {self.center})"


def dump() -> list[Node]:
    sh("uiautomator", "dump", "/data/local/tmp/ui.xml")
    xml = sh("cat", "/data/local/tmp/ui.xml")
    start = xml.find("<?xml")
    if start < 0:
        start = xml.find("<hierarchy")
    root = ET.fromstring(xml[start:])
    nodes = []
    for n in root.iter("node"):
        try:
            nodes.append(Node(n.get("text", ""), n.get("content-desc", ""), n.get("class", ""), n.get("bounds", "")))
        except ValueError:
            continue
    return nodes


def find_text(text: str, contains: bool = False, last: bool = False, timeout: float = 0) -> Node | None:
    deadline = time.time() + timeout
    while True:
        nodes = dump()
        matches = [
            n for n in nodes
            if (text in n.text if contains else n.text == text)
        ]
        if matches:
            return matches[-1] if last else matches[0]
        if time.time() >= deadline:
            return None
        time.sleep(0.4)


def wait_text(text: str, contains: bool = False, timeout: float = 15) -> Node:
    node = find_text(text, contains=contains, timeout=timeout)
    if node is None:
        raise AssertionError(f"等待界面文本失败: {text!r}（{timeout}s）")
    return node


def tap(node: Node) -> None:
    x, y = node.center
    sh("input", "tap", str(x), str(y))


def tap_text(text: str, contains: bool = False, last: bool = False, timeout: float = 15) -> Node:
    node = find_text(text, contains=contains, last=last, timeout=timeout)
    if node is None:
        raise AssertionError(f"找不到可点击文本: {text!r}")
    tap(node)
    return node


def tap_desc(desc: str, timeout: float = 10) -> None:
    deadline = time.time() + timeout
    while time.time() < deadline:
        for n in dump():
            if n.desc == desc:
                tap(n)
                return
        time.sleep(0.4)
    raise AssertionError(f"找不到 content-desc: {desc!r}")


def wait_gone(text: str, timeout: float = 10) -> None:
    deadline = time.time() + timeout
    while time.time() < deadline:
        if find_text(text) is None:
            return
        time.sleep(0.3)
    raise AssertionError(f"文本仍然存在: {text!r}")


def hide_keyboard() -> None:
    if "mInputShown=true" in sh("dumpsys", "input_method"):
        sh("input", "keyevent", "4")
        time.sleep(0.4)


def read_rows(sql: str, params: tuple = ()) -> list[tuple]:
    with tempfile.TemporaryDirectory() as tmp:
        base = os.path.join(tmp, "fitness_agent.db")
        for suffix in ("", "-wal", "-shm"):
            rc, out, _ = adb_bytes("exec-out", "run-as", PKG, "cat", DB_REL + suffix)
            if rc == 0 and out:
                with open(base + suffix, "wb") as f:
                    f.write(out)
        if not os.path.exists(base):
            raise AssertionError("无法读取应用数据库，请确认安装的是 debug 包")
        con = sqlite3.connect(base)
        try:
            return con.execute(sql, params).fetchall()
        finally:
            con.close()


def expect_rows(sql: str, desc: str, check, params: tuple = (), timeout: float = 10) -> list[tuple]:
    deadline = time.time() + timeout
    last: list[tuple] = []
    while time.time() < deadline:
        try:
            last = read_rows(sql, params)
        except Exception:
            last = []
        if last and check(last):
            return last
        time.sleep(0.5)
    raise AssertionError(f"数据库断言失败: {desc}，实际: {last}")


def screenshot(tag: str) -> str:
    path = os.path.join(tempfile.gettempdir(), f"e2e_{tag}.png")
    rc, out, _ = adb_bytes("exec-out", "screencap", "-p")
    if rc == 0 and out:
        with open(path, "wb") as f:
            f.write(out)
    return path


def start_emulator_if_needed(avd: str) -> None:
    devices = adb("devices").strip().splitlines()[1:]
    if any(line.strip() and "\tdevice" in line for line in devices):
        log("检测到已连接设备")
        return
    emulator = os.environ.get("EMULATOR", os.path.join(SDK, "emulator", "emulator.exe"))
    log(f"启动模拟器 {avd}")
    subprocess.Popen(
        [emulator, "-avd", avd, "-no-window", "-no-audio", "-no-boot-anim", "-gpu", "swiftshader_indirect"],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    )
    adb("wait-for-device", timeout=180)
    deadline = time.time() + 180
    while time.time() < deadline:
        if sh("getprop", "sys.boot_completed").strip() == "1":
            log("模拟器启动完成")
            return
        time.sleep(3)
    raise SystemExit("模拟器启动超时")


def install(apk: str) -> None:
    if not os.path.exists(apk):
        raise SystemExit(f"APK 不存在: {apk}（先执行 gradlew assembleDebug）")
    log(f"安装 {apk}")
    adb("install", "-r", apk, timeout=180)
    log("清空应用数据（全新库）")
    sh("pm", "clear", PKG)
    sh("am", "start", "-n", f"{PKG}/.MainActivity")
    time.sleep(2.5)
    allow = find_text("Allow", timeout=6)
    if allow is not None:
        log("授予通知权限")
        tap(allow)
        time.sleep(1.5)
    wait_text("今日训练", timeout=20)


def run_flow() -> None:
    log("动作库：切到「动作」并打开杠铃卧推")
    tap_text("动作")
    wait_text("精选动作")
    tap_text("杠铃卧推")
    tap_text("用此动作开始训练")
    wait_text("记录本组")

    log("训练：录入 60kg × 8")
    edits = [n for n in dump() if n.cls.endswith("EditText")]
    if len(edits) < 2:
        raise AssertionError(f"训练输入框数量异常: {edits}")
    tap(edits[0])
    sh("input", "text", "60")
    time.sleep(0.4)
    edits = [n for n in dump() if n.cls.endswith("EditText")]
    reps = next(n for n in edits if n.text != "60")
    tap(reps)
    sh("input", "text", "8")
    time.sleep(0.4)
    hide_keyboard()
    tap_text("记录本组")

    log("训练：等待双通道组间歇提示并开始计时")
    wait_text("继续，开始间歇", timeout=15)
    set_row = expect_rows(
        "SELECT weightKg, reps, sessionId FROM exercise_log ORDER BY id DESC LIMIT 1",
        "一组已落库且归属会话",
        lambda rows: abs(rows[0][0] - 60.0) < 1e-6 and rows[0][1] == 8 and rows[0][2] is not None,
    )
    session_id = set_row[0][2]
    log(f"已记录一组，sessionId={session_id}")
    tap_text("继续，开始间歇")
    wait_text("后休息", contains=True, timeout=10)
    expect_rows(
        "SELECT targetRestSeconds FROM exercise_library WHERE name = '杠铃卧推'",
        "卧推预设间歇 120s",
        lambda rows: rows[0][0] == 120,
    )
    time.sleep(1.2)

    log("训练：提前跳过并结束会话")
    tap_text("提前跳过")
    tap_text("结束")
    wait_text("结束本场训练？")
    tap_text("结束", last=True)
    # 从动作库发起的会话结束后回到原 Tab（动作），需先回训练首页再校验
    wait_text("训练", timeout=10)
    tap_text("训练")
    wait_text("已完成", timeout=15)
    expect_rows(
        "SELECT endedAt FROM workout_session WHERE id = ?",
        "会话已写入结束时间",
        lambda rows: rows[0][0] is not None,
        params=(session_id,),
    )

    log("饮食：早餐记入 150g 鸡胸肉")
    tap_text("早餐")
    wait_text("早餐记录")
    amount = next((n for n in dump() if n.cls.endswith("EditText") and n.text == "100"), None)
    if amount is None:
        raise AssertionError("找不到默认克数输入框")
    tap(amount)
    sh("input", "keyevent", "123")
    for _ in range(6):
        sh("input", "keyevent", "67")
    sh("input", "text", "150")
    hide_keyboard()
    tap_text("记入")
    expect_rows(
        "SELECT foodName, quantity, mealType FROM food_log ORDER BY id DESC LIMIT 1",
        "早餐 150g 已落库",
        lambda rows: rows[0][0].startswith("鸡胸肉") and abs(rows[0][1] - 150.0) < 1e-6
        and rows[0][2] == "breakfast",
    )
    tap_desc("关闭")

    log("饮水：+500ml")
    tap_text("饮水")
    wait_text("饮水记录")
    tap_text("+500 ml")
    expect_rows(
        "SELECT COALESCE(SUM(amountMl), 0) FROM water_log",
        "饮水累计 500ml",
        lambda rows: rows[0][0] == 500,
    )

    log("体重：记录 70kg")
    tap_text("记体重")
    wait_text("记录体重")
    weight_field = next(n for n in dump() if n.cls.endswith("EditText"))
    tap(weight_field)
    sh("input", "text", "70")
    hide_keyboard()
    tap_text("保存")
    expect_rows(
        "SELECT weightKg FROM weight_log ORDER BY id DESC LIMIT 1",
        "体重 70kg 已落库",
        lambda rows: abs(rows[0][0] - 70.0) < 1e-6,
    )

    log("我的：保存热量目标 2200 kcal")
    tap_text("我的")
    wait_text("每日目标")
    first_field = next(n for n in dump() if n.cls.endswith("EditText"))
    tap(first_field)
    sh("input", "text", "2200")
    hide_keyboard()
    tap_text("保存目标")
    expect_rows(
        "SELECT calorieTarget FROM nutrition_goal WHERE id = 1",
        "热量目标 2200",
        lambda rows: rows[0][0] is not None and abs(rows[0][0] - 2200.0) < 1e-6,
    )

    log("模版：新建文件夹 E2E")
    tap_text("训练")
    wait_text("今日训练")
    tap_text("个人模版")
    for _ in range(5):
        if find_text("新增文件夹") is not None:
            break
        sh("input", "swipe", "540", "1900", "540", "1200", "300")
        time.sleep(0.5)
    tap_text("新增文件夹")
    time.sleep(1)
    name_field = next(n for n in dump() if n.cls.endswith("EditText"))
    tap(name_field)
    sh("input", "text", "E2E")
    hide_keyboard()
    tap_text("创建")
    expect_rows(
        "SELECT name FROM template_folder ORDER BY id DESC LIMIT 1",
        "模版文件夹 E2E 已落库",
        lambda rows: rows[0][0] == "E2E",
    )

    log("历史：确认会话出现在历史中")
    tap_text("历史")
    wait_text("第1练")
    wait_text("已完成")

    before = {
        "session": read_rows("SELECT id, title, planLabel, endedAt FROM workout_session"),
        "sets": read_rows("SELECT exerciseName, weightKg, reps FROM exercise_log"),
        "food": read_rows("SELECT foodName, quantity, mealType FROM food_log"),
        "water": read_rows("SELECT SUM(amountMl) FROM water_log"),
        "weight": read_rows("SELECT weightKg FROM weight_log"),
        "goal": read_rows("SELECT calorieTarget FROM nutrition_goal"),
        "folder": read_rows("SELECT name FROM template_folder"),
    }

    log("首页：删除今日训练记录（需二次确认）")
    tap_text("训练")
    wait_text("今日训练")
    tap_desc("删除训练")
    wait_text("删除这条训练记录？")
    tap_text("删除")
    wait_text("今天还没有训练", timeout=15)
    expect_rows(
        "SELECT COUNT(*) FROM workout_session",
        "会话已删除",
        lambda rows: rows[0][0] == 0,
    )
    expect_rows(
        "SELECT COUNT(*) FROM exercise_log",
        "组记录随会话一并删除",
        lambda rows: rows[0][0] == 0,
    )

    shot = screenshot("success")
    print("\n=== E2E PASS ===")
    print(f"会话（删除前）: {before['session']}")
    print(f"训练组（删除前）: {before['sets']}")
    print(f"饮食: {before['food']}")
    print(f"饮水/体重: {before['water']} / {before['weight']}")
    print(f"目标: {before['goal']}")
    print(f"模版: {before['folder']}")
    print("删除后会话/组记录: 0 / 0")
    print(f"截图: {shot}")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--apk", default=DEFAULT_APK)
    parser.add_argument("--avd", default=os.environ.get("AVD", "fitness_api35"))
    parser.add_argument("--skip-emulator", action="store_true")
    args = parser.parse_args()

    try:
        if not args.skip_emulator:
            start_emulator_if_needed(args.avd)
        install(args.apk)
        run_flow()
        return 0
    except Exception as exc:  # noqa: BLE001 - 测试脚本需要把失败现场留下来
        shot = screenshot("failure")
        print(f"\n=== E2E FAIL: {exc} ===", file=sys.stderr)
        print(f"失败截图: {shot}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
