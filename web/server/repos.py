"""仓库层：对齐 Android 端 data/repository/*.kt 的业务规则（会话复用、组序号、汇总口径）。"""

import sqlite3
import time
from datetime import date as _date
from datetime import timedelta

from . import calc, catalog


def now_ms() -> int:
    return int(time.time() * 1000)


def today() -> str:
    return _date.today().isoformat()


def _row(row: sqlite3.Row | None) -> dict | None:
    if row is None:
        return None
    data = dict(row)
    if "isFeatured" in data:
        data["isFeatured"] = bool(data["isFeatured"])
    if "isBodyweight" in data:
        data["isBodyweight"] = bool(data["isBodyweight"])
    return data


def _rows(rows) -> list[dict]:
    return [_row(r) for r in rows]


# ---------- 动作库 ----------

def exercises(conn) -> list[dict]:
    return _rows(conn.execute("SELECT * FROM exercise_library ORDER BY id ASC").fetchall())


def exercise_by_name(conn, name: str) -> dict | None:
    return _row(conn.execute("SELECT * FROM exercise_library WHERE name = ? LIMIT 1", (name,)).fetchone())


def exercise_usage(conn) -> dict[str, int]:
    rows = conn.execute(
        "SELECT exerciseName AS name, COUNT(*) AS uses FROM exercise_log GROUP BY exerciseName"
    ).fetchall()
    return {r["name"]: r["uses"] for r in rows}


def add_exercise(conn, name: str, body_part: str, equipment: str, rest_text: str) -> None:
    name = name.strip()
    if not name:
        return
    try:
        rest = int(rest_text)
    except (TypeError, ValueError):
        rest = 90
    if rest not in range(10, 601):
        rest = 90
    conn.execute(
        "INSERT OR REPLACE INTO exercise_library (`name`, `category`, `defaultBodyweightKg`, "
        "`targetRestSeconds`, `kcalCoefficient`, `source`, `bodyPart`, `subBodyPart`, "
        "`equipment`, `isFeatured`) VALUES (?,?,?,?,?,?,?,?,?,?)",
        (
            name,
            catalog.CATEGORY_COMPOUND,
            60.0,
            rest,
            catalog.COMPOUND_COEFFICIENT,
            catalog.SOURCE_MANUAL,
            body_part,
            None,
            equipment,
            0,
        ),
    )
    conn.commit()


# ---------- 训练会话 ----------

def active_session(conn) -> dict | None:
    return _row(
        conn.execute(
            "SELECT * FROM workout_session WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1"
        ).fetchone()
    )


def session_by_id(conn, session_id: int) -> dict | None:
    return _row(conn.execute("SELECT * FROM workout_session WHERE id = ?", (session_id,)).fetchone())


def ensure_active_session(conn, day: str) -> dict:
    """首页/FAB 入口：已有进行中会话就继续，不再新建。"""
    existing = active_session(conn)
    if existing:
        return existing
    return create_session(conn, day, "自由训练", [])


def start_session(conn, day: str, plan_label: str, planned: list[str]) -> dict:
    """计划/模版入口：空会话直接套用计划；已有记录的会话先收尾再开新的一场。"""
    active = active_session(conn)
    if active:
        has_logs = conn.execute(
            "SELECT 1 FROM exercise_log WHERE sessionId = ? LIMIT 1", (active["id"],)
        ).fetchone()
        if not has_logs:
            joined = "|".join(planned)
            started_at = now_ms()
            conn.execute(
                "UPDATE workout_session SET planLabel = ?, plannedExercises = ?, startedAt = ? WHERE id = ?",
                (plan_label, joined, started_at, active["id"]),
            )
            conn.commit()
            active.update(planLabel=plan_label, plannedExercises=joined, startedAt=started_at)
            return active
        finish_session(conn, active["id"])
    return create_session(conn, day, plan_label, planned)


def create_session(conn, day: str, plan_label: str, planned: list[str]) -> dict:
    count_on = conn.execute(
        "SELECT COUNT(*) AS c FROM workout_session WHERE date = ?", (day,)
    ).fetchone()["c"]
    started_at = now_ms()
    joined = "|".join(planned)
    cur = conn.execute(
        "INSERT INTO workout_session (`date`, `title`, `planLabel`, `startedAt`, `endedAt`, "
        "`plannedExercises`) VALUES (?,?,?,?,NULL,?)",
        (day, f"第{count_on + 1}练", plan_label, started_at, joined),
    )
    conn.commit()
    return {
        "id": cur.lastrowid,
        "date": day,
        "title": f"第{count_on + 1}练",
        "planLabel": plan_label,
        "startedAt": started_at,
        "endedAt": None,
        "plannedExercises": joined,
    }


def finish_session(conn, session_id: int, ended_at: int | None = None) -> None:
    conn.execute(
        "UPDATE workout_session SET endedAt = ? WHERE id = ?", (ended_at or now_ms(), session_id)
    )
    conn.commit()


def delete_session(conn, session_id: int) -> None:
    """级联删除本场的所有组记录，与 WorkoutSessionDao.deleteWithSets 一致。"""
    conn.execute("DELETE FROM exercise_log WHERE sessionId = ?", (session_id,))
    conn.execute("DELETE FROM workout_session WHERE id = ?", (session_id,))
    conn.commit()


def logs_by_session(conn, session_id: int) -> list[dict]:
    return _rows(
        conn.execute(
            "SELECT * FROM exercise_log WHERE sessionId = ? ORDER BY id ASC", (session_id,)
        ).fetchall()
    )


def logs_by_date(conn, day: str) -> list[dict]:
    return _rows(
        conn.execute("SELECT * FROM exercise_log WHERE date = ? ORDER BY id ASC", (day,)).fetchall()
    )


def logs_since(conn, from_date: str) -> list[dict]:
    return _rows(
        conn.execute(
            "SELECT * FROM exercise_log WHERE date >= ? ORDER BY date ASC, id ASC", (from_date,)
        ).fetchall()
    )


def last_log(conn, exercise_name: str) -> dict | None:
    return _row(
        conn.execute(
            "SELECT * FROM exercise_log WHERE exerciseName = ? ORDER BY id DESC LIMIT 1",
            (exercise_name,),
        ).fetchone()
    )


def next_set_number(conn, session_id: int, exercise_name: str) -> int:
    return sum(1 for log in logs_by_session(conn, session_id) if log["exerciseName"] == exercise_name) + 1


def add_set(
    conn,
    session_id: int,
    day: str,
    exercise: dict,
    set_number: int,
    weight_kg: float,
    reps: int,
    is_bodyweight: bool,
) -> int:
    cur = conn.execute(
        "INSERT INTO exercise_log (`date`, `exerciseName`, `setNumber`, `weightKg`, `reps`, "
        "`isBodyweight`, `source`, `sessionId`, `createdAt`) VALUES (?,?,?,?,?,?,?,?,?)",
        (
            day,
            exercise["name"],
            set_number,
            weight_kg,
            reps,
            1 if is_bodyweight else 0,
            catalog.SOURCE_MANUAL,
            session_id,
            now_ms(),
        ),
    )
    conn.commit()
    return cur.lastrowid


def delete_set(conn, log_id: int) -> None:
    conn.execute("DELETE FROM exercise_log WHERE id = ?", (log_id,))
    conn.commit()


def session_snapshot(conn, session_id: int) -> dict | None:
    session = session_by_id(conn, session_id)
    if session is None:
        return None
    logs = logs_by_session(conn, session_id)
    library = {e["name"]: e for e in exercises(conn)}
    stats: dict[str, dict] = {}
    for log in logs:
        stat = stats.setdefault(
            log["exerciseName"],
            {"exerciseName": log["exerciseName"], "sets": 0, "totalReps": 0, "volume": 0.0, "estimatedKcal": 0.0},
        )
        stat["sets"] += 1
        stat["totalReps"] += log["reps"]
        stat["volume"] += calc.set_volume(log["weightKg"], log["reps"])
    for name, stat in stats.items():
        sets = [log for log in logs if log["exerciseName"] == name]
        category = library.get(name, {}).get("category", catalog.CATEGORY_COMPOUND)
        stat["estimatedKcal"] = calc.session_kcal(sets, category)
    return {
        "session": session,
        "logs": logs,
        "stats": stats,
        "totals": {
            "totalVolume": sum(s["volume"] for s in stats.values()),
            "totalKcal": sum(s["estimatedKcal"] for s in stats.values()),
        },
    }


def summarize(conn, session: dict) -> dict:
    logs = logs_by_session(conn, session["id"])
    library = {e["name"]: e for e in exercises(conn)}
    volume = sum(calc.set_volume(log["weightKg"], log["reps"]) for log in logs)
    kcal = 0.0
    names: list[str] = []
    for log in logs:
        if log["exerciseName"] not in names:
            names.append(log["exerciseName"])
    for name in names:
        sets = [log for log in logs if log["exerciseName"] == name]
        category = library.get(name, {}).get("category", catalog.CATEGORY_COMPOUND)
        kcal += calc.session_kcal(sets, category)
    return {
        "session": session,
        "sets": len(logs),
        "exerciseCount": len(names),
        "totalVolume": volume,
        "totalKcal": kcal,
    }


def sessions_on(conn, day: str) -> list[dict]:
    rows = conn.execute(
        "SELECT * FROM workout_session WHERE date = ? ORDER BY startedAt ASC", (day,)
    ).fetchall()
    return [summarize(conn, _row(r)) for r in rows]


def recent_sessions(conn, limit: int = 60) -> list[dict]:
    rows = conn.execute(
        "SELECT * FROM workout_session WHERE endedAt IS NOT NULL ORDER BY startedAt DESC LIMIT ?",
        (limit,),
    ).fetchall()
    return [summarize(conn, _row(r)) for r in rows]


# ---------- 饮食 ----------

def foods(conn) -> list[dict]:
    return _rows(conn.execute("SELECT * FROM food_library ORDER BY id ASC").fetchall())


def add_food(conn, day: str, food_name: str, quantity: float, meal_type: str) -> None:
    food = conn.execute("SELECT * FROM food_library WHERE name = ? LIMIT 1", (food_name,)).fetchone()
    if food is None:
        return
    conn.execute(
        "INSERT INTO food_log (`date`, `foodName`, `quantity`, `caloriesPerBasis`, `proteinPerBasis`, "
        "`carbsPerBasis`, `fatPerBasis`, `source`, `measureType`, `unitName`, `mealType`, `loggedAt`) "
        "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
        (
            day,
            food["name"],
            quantity,
            food["caloriesPerBasis"],
            food["proteinPerBasis"],
            food["carbsPerBasis"],
            food["fatPerBasis"],
            food["source"] or catalog.SOURCE_PRESET,
            food["measureType"],
            food["unitName"],
            meal_type,
            now_ms(),
        ),
    )
    conn.commit()


def delete_food_log(conn, log_id: int) -> None:
    conn.execute("DELETE FROM food_log WHERE id = ?", (log_id,))
    conn.commit()


def food_logs_for(conn, day: str) -> list[dict]:
    return _rows(conn.execute("SELECT * FROM food_log WHERE date = ? ORDER BY id ASC", (day,)).fetchall())


def intake_for(conn, day: str) -> dict:
    totals = {"calories": 0.0, "protein": 0.0, "carbs": 0.0, "fat": 0.0}
    for log in food_logs_for(conn, day):
        factor = calc.basis_factor(log["quantity"], log["measureType"])
        totals["calories"] += factor * log["caloriesPerBasis"]
        totals["protein"] += factor * log["proteinPerBasis"]
        totals["carbs"] += factor * log["carbsPerBasis"]
        totals["fat"] += factor * log["fatPerBasis"]
    return totals


# ---------- 目标 / 饮水 / 体重 ----------

def goal(conn) -> dict:
    row = conn.execute("SELECT * FROM nutrition_goal WHERE id = 1").fetchone()
    if row is None:
        return {
            "id": 1,
            "calorieTarget": None,
            "proteinTargetG": None,
            "carbTargetG": None,
            "fatTargetG": None,
            "waterTargetMl": None,
        }
    return dict(row)


def save_goal(conn, targets: dict) -> None:
    conn.execute(
        "INSERT OR REPLACE INTO nutrition_goal (`id`, `calorieTarget`, `proteinTargetG`, "
        "`carbTargetG`, `fatTargetG`, `waterTargetMl`) VALUES (1,?,?,?,?,?)",
        (
            targets.get("calorieTarget"),
            targets.get("proteinTargetG"),
            targets.get("carbTargetG"),
            targets.get("fatTargetG"),
            targets.get("waterTargetMl"),
        ),
    )
    conn.commit()


def add_water(conn, day: str, amount_ml: int) -> None:
    if amount_ml <= 0:
        return
    conn.execute(
        "INSERT INTO water_log (`date`, `amountMl`, `loggedAt`) VALUES (?,?,?)",
        (day, amount_ml, now_ms()),
    )
    conn.commit()


def water_for(conn, day: str) -> int:
    return conn.execute(
        "SELECT COALESCE(SUM(amountMl), 0) AS total FROM water_log WHERE date = ?", (day,)
    ).fetchone()["total"]


def log_weight(conn, day: str, weight_kg: float) -> None:
    if weight_kg <= 0.0:
        return
    conn.execute(
        "INSERT INTO weight_log (`date`, `weightKg`, `loggedAt`) VALUES (?,?,?)",
        (day, weight_kg, now_ms()),
    )
    conn.commit()


def latest_weight(conn) -> dict | None:
    return _row(
        conn.execute("SELECT * FROM weight_log ORDER BY loggedAt DESC LIMIT 1").fetchone()
    )


# ---------- 模版 ----------

def folders(conn) -> list[dict]:
    folder_rows = conn.execute("SELECT * FROM template_folder ORDER BY createdAt ASC").fetchall()
    template_rows = conn.execute("SELECT * FROM workout_template ORDER BY createdAt ASC").fetchall()
    result = []
    for folder in folder_rows:
        templates = []
        for template in template_rows:
            if template["folderId"] != folder["id"]:
                continue
            items = conn.execute(
                "SELECT * FROM template_item WHERE templateId = ? ORDER BY orderIndex ASC",
                (template["id"],),
            ).fetchall()
            templates.append(
                {
                    "template": dict(template),
                    "exerciseNames": [i["exerciseName"] for i in items],
                }
            )
        result.append({"folder": dict(folder), "templates": templates})
    return result


def create_folder(conn, name: str) -> int:
    trimmed = name.strip()
    if not trimmed:
        return -1
    cur = conn.execute(
        "INSERT INTO template_folder (`name`, `createdAt`) VALUES (?,?)", (trimmed, now_ms())
    )
    conn.commit()
    return cur.lastrowid


def create_template(conn, folder_id: int, name: str, exercise_names: list[str]) -> int:
    trimmed = name.strip()
    if not trimmed:
        return -1
    cur = conn.execute(
        "INSERT INTO workout_template (`folderId`, `name`, `createdAt`) VALUES (?,?,?)",
        (folder_id, trimmed, now_ms()),
    )
    template_id = cur.lastrowid
    for index, exercise_name in enumerate(exercise_names):
        conn.execute(
            "INSERT INTO template_item (`templateId`, `exerciseName`, `orderIndex`) VALUES (?,?,?)",
            (template_id, exercise_name, index),
        )
    conn.commit()
    return template_id


# ---------- 挑战统计 ----------

def challenge_stats(conn) -> dict:
    today_date = _date.today()
    week_start = today_date - timedelta(days=today_date.weekday())
    week_logs = logs_since(conn, week_start.isoformat())
    recent = logs_since(conn, (today_date - timedelta(days=60)).isoformat())
    dates = {log["date"] for log in recent}

    streak = 0
    cursor = today_date
    while cursor.isoformat() in dates:
        streak += 1
        cursor -= timedelta(days=1)

    week_dates = []
    for log in week_logs:
        if log["date"] not in week_dates:
            week_dates.append(log["date"])
    names: list[str] = []
    for log in week_logs:
        if log["exerciseName"] not in names:
            names.append(log["exerciseName"])
    week_kcal = sum(
        calc.session_kcal([log for log in week_logs if log["exerciseName"] == name], catalog.CATEGORY_COMPOUND)
        for name in names
    )

    return {
        "weekStart": week_start.isoformat(),
        "weekVolume": sum(calc.set_volume(log["weightKg"], log["reps"]) for log in week_logs),
        "weekSessions": len(week_dates),
        "weekKcal": week_kcal,
        "streakDays": streak,
    }
