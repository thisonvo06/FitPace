"""REST 接口：把 App 的 ViewModel 能力平移到 HTTP，前端拿到的是同一套数据结构。"""

import csv
import io
import sqlite3
from contextlib import closing
from datetime import date, datetime, timedelta

from fastapi import APIRouter, HTTPException, Response
from pydantic import BaseModel

from . import calc, catalog, db, repos

router = APIRouter(prefix="/api")


def conn():
    return closing(db.connect())


class FoodLogIn(BaseModel):
    mealType: str
    foodName: str
    quantity: float


class WaterIn(BaseModel):
    amountMl: int


class WeightIn(BaseModel):
    weightKg: float


class GoalIn(BaseModel):
    calorieTarget: float | None = None
    proteinTargetG: float | None = None
    carbTargetG: float | None = None
    fatTargetG: float | None = None
    waterTargetMl: int | None = None


class FolderIn(BaseModel):
    name: str


class TemplateIn(BaseModel):
    folderId: int
    name: str
    exerciseNames: list[str] = []


class SessionStartIn(BaseModel):
    planLabel: str
    exerciseNames: list[str] = []


class SetIn(BaseModel):
    exerciseName: str
    weightKg: float | None = None
    reps: int
    isBodyweight: bool = False


class ExerciseIn(BaseModel):
    name: str
    bodyPart: str
    equipment: str
    restSeconds: str = "90"


# 静息消耗按全天固定估算：1 MET ≈ 1 kcal/(kg·h) × 体重 × 24 h。
# 体重取 weight_log 最近一次，未记录时按 70 kg 估算。
RESTING_KCAL_PER_KG_HOUR = 1.0
RESTING_HOURS_PER_DAY = 24.0
DEFAULT_RESTING_WEIGHT_KG = 70.0


def _resting_meta(weight_kg: float | None) -> dict:
    used_weight = weight_kg if weight_kg and weight_kg > 0 else DEFAULT_RESTING_WEIGHT_KG
    return {
        "kcal": round(used_weight * RESTING_KCAL_PER_KG_HOUR * RESTING_HOURS_PER_DAY, 1),
        "weightKg": used_weight,
        "weightEstimated": not (weight_kg and weight_kg > 0),
        "hours": RESTING_HOURS_PER_DAY,
        "kcalPerKgHour": RESTING_KCAL_PER_KG_HOUR,
    }


def _catalog_meta() -> dict:
    """目录与消耗估算的公开元数据，前端据此展示，避免把系数写死在界面里。"""
    return {
        "version": catalog.CATALOG_VERSION,
        "exerciseCount": len(catalog.EXERCISES),
        "guideCount": len(catalog.GUIDES),
        "poseCount": len(catalog.POSE_FRAMES),
        "foodCount": len(catalog.FOODS),
        "planCount": len(catalog.OFFICIAL_PLANS),
        "coefficientVersion": catalog.COEFFICIENT_VERSION,
        "compoundCoefficient": catalog.COMPOUND_COEFFICIENT,
        "isolationCoefficient": catalog.ISOLATION_COEFFICIENT,
        "setBaselineKcal": catalog.SET_BASELINE_KCAL,
    }


@router.get("/bootstrap")
def bootstrap():
    """首页一次性取全量状态，等价于 HomeViewModel.refresh()。"""
    day = repos.today()
    with conn() as c:
        sessions = repos.sessions_on(c, day)
        goal = repos.goal(c)
        intake = repos.intake_for(c, day)
        weight = repos.latest_weight(c)
        burned = sum(s["totalKcal"] for s in sessions)
        resting = _resting_meta(weight["weightKg"] if weight else None)
        totalBurn = burned + resting["kcal"]
        return {
            "date": day,
            "intake": intake,
            "goal": goal,
            "waterMl": repos.water_for(c, day),
            "weightKg": weight["weightKg"] if weight else None,
            "burnedKcal": burned,
            "resting": resting,
            "totalBurnKcal": round(totalBurn, 1),
            "netBalance": round(intake["calories"] - totalBurn, 1),
            # 保留旧口径，便于历史/对照，不参与界面主指标
            "netBalanceExerciseOnly": round(intake["calories"] - burned, 1),
            "sessions": sessions,
            "foods": repos.foods(c),
            "foodLogs": repos.food_logs_for(c, day),
            "folders": repos.folders(c),
            "exercises": repos.exercises(c),
            "officialPlans": [
                {"name": n, "focus": f, "exerciseNames": names} for n, f, names in catalog.OFFICIAL_PLANS
            ],
            "mealLabels": catalog.MEAL_LABELS,
            "bodyPartGroups": [
                {"label": label, "part": part, "subPart": sub} for label, part, sub in catalog.BODY_PART_GROUPS
            ],
            "equipmentOrdered": catalog.EQUIPMENT_ORDERED,
            "catalog": {
                **_catalog_meta(),
            },
        }


@router.post("/food-logs")
def add_food_log(payload: FoodLogIn):
    with conn() as c:
        repos.add_food(c, repos.today(), payload.foodName, payload.quantity, payload.mealType)
    return {"ok": True}


@router.delete("/food-logs/{log_id}")
def delete_food_log(log_id: int):
    with conn() as c:
        repos.delete_food_log(c, log_id)
    return {"ok": True}


@router.post("/water")
def add_water(payload: WaterIn):
    with conn() as c:
        repos.add_water(c, repos.today(), payload.amountMl)
    return {"ok": True}


@router.post("/weight")
def add_weight(payload: WeightIn):
    with conn() as c:
        repos.log_weight(c, repos.today(), payload.weightKg)
    return {"ok": True}


@router.put("/goal")
def save_goal(payload: GoalIn):
    with conn() as c:
        repos.save_goal(c, payload.model_dump())
    return {"ok": True}


@router.post("/folders")
def add_folder(payload: FolderIn):
    with conn() as c:
        return {"id": repos.create_folder(c, payload.name)}


@router.post("/templates")
def add_template(payload: TemplateIn):
    with conn() as c:
        return {"id": repos.create_template(c, payload.folderId, payload.name, payload.exerciseNames)}


@router.get("/session/active")
def get_active_session():
    """训练进行中页的状态，等价于 TrainingViewModel 的 session + snapshot。"""
    with conn() as c:
        session = repos.active_session(c)
        if session is None:
            return {"session": None}
        snapshot = repos.session_snapshot(c, session["id"])
        return {
            "session": snapshot["session"],
            "logs": snapshot["logs"],
            "stats": snapshot["stats"],
            "totalVolume": snapshot["totals"]["totalVolume"],
            "totalKcal": snapshot["totals"]["totalKcal"],
            "exercises": repos.exercises(c),
            "usage": repos.exercise_usage(c),
            "lastLogged": snapshot["logs"][-1]["exerciseName"] if snapshot["logs"] else None,
        }


@router.post("/session/ensure")
def ensure_session():
    with conn() as c:
        session = repos.ensure_active_session(c, repos.today())
        snapshot = repos.session_snapshot(c, session["id"])
        return {
            "session": session,
            "logs": snapshot["logs"],
            "stats": snapshot["stats"],
            "totalVolume": snapshot["totals"]["totalVolume"],
            "totalKcal": snapshot["totals"]["totalKcal"],
            "exercises": repos.exercises(c),
            "usage": repos.exercise_usage(c),
            "lastLogged": snapshot["logs"][-1]["exerciseName"] if snapshot["logs"] else None,
        }


@router.post("/session/start")
def start_session(payload: SessionStartIn):
    with conn() as c:
        session = repos.start_session(c, repos.today(), payload.planLabel, payload.exerciseNames)
        snapshot = repos.session_snapshot(c, session["id"])
        return {
            "session": session,
            "logs": snapshot["logs"],
            "stats": snapshot["stats"],
            "totalVolume": snapshot["totals"]["totalVolume"],
            "totalKcal": snapshot["totals"]["totalKcal"],
            "exercises": repos.exercises(c),
            "usage": repos.exercise_usage(c),
            "lastLogged": None,
        }


@router.post("/session/{session_id}/finish")
def finish_session(session_id: int):
    with conn() as c:
        repos.finish_session(c, session_id)
    return {"ok": True}


@router.delete("/session/{session_id}")
def delete_session(session_id: int):
    with conn() as c:
        repos.delete_session(c, session_id)
    return {"ok": True}


@router.post("/sets")
def add_set(payload: SetIn):
    """录一组。组序号以落库状态为准，与 TrainingViewModel.addSet 的双通道判定前置条件一致。"""
    with conn() as c:
        session = repos.active_session(c)
        if session is None:
            raise HTTPException(status_code=409, detail="没有进行中的训练会话")
        exercise = repos.exercise_by_name(c, payload.exerciseName)
        if exercise is None:
            raise HTTPException(status_code=404, detail="动作不存在")
        if payload.reps <= 0:
            raise HTTPException(status_code=422, detail="请填写有效的重量与次数")
        weight = payload.weightKg
        if weight is None:
            if not payload.isBodyweight:
                raise HTTPException(status_code=422, detail="请填写有效的重量与次数")
            weight = exercise["defaultBodyweightKg"]
        set_number = repos.next_set_number(c, session["id"], exercise["name"])
        log_id = repos.add_set(
            c,
            session["id"],
            session["date"],
            exercise,
            set_number,
            weight,
            payload.reps,
            payload.isBodyweight,
        )
        snapshot = repos.session_snapshot(c, session["id"])
        return {
            "id": log_id,
            "setNumber": set_number,
            "targetRestSeconds": exercise["targetRestSeconds"] or 90,
            "logs": snapshot["logs"],
            "stats": snapshot["stats"],
            "totalVolume": snapshot["totals"]["totalVolume"],
            "totalKcal": snapshot["totals"]["totalKcal"],
        }


@router.delete("/sets/{log_id}")
def delete_set(log_id: int):
    with conn() as c:
        repos.delete_set(c, log_id)
    return {"ok": True}


@router.get("/library")
def library():
    with conn() as c:
        return {"exercises": repos.exercises(c), "usage": repos.exercise_usage(c)}


@router.post("/exercises")
def add_exercise(payload: ExerciseIn):
    with conn() as c:
        repos.add_exercise(c, payload.name, payload.bodyPart, payload.equipment, payload.restSeconds)
    return {"ok": True}


@router.get("/history")
def history():
    with conn() as c:
        sessions = repos.recent_sessions(c, 120)
        groups: dict[str, list] = {}
        for summary in sessions:
            groups.setdefault(summary["session"]["date"], []).append(summary)
        ordered = [
            {"date": day, "sessions": list(reversed(groups[day]))}
            for day in sorted(groups, reverse=True)
        ]
        return {
            "groups": ordered,
            "totalVolume": sum(s["totalVolume"] for s in sessions),
            "totalSessions": len(sessions),
        }


@router.get("/challenge")
def challenge():
    with conn() as c:
        return repos.challenge_stats(c)


@router.get("/profile")
def profile():
    with conn() as c:
        weight = repos.latest_weight(c)
        return {
            "goal": repos.goal(c),
            "weightKg": weight["weightKg"] if weight else None,
            "exerciseCount": len(repos.exercises(c)),
            "catalog": _catalog_meta(),
        }


# ---------------------------------------------------------------------------
# 动作示范目录：与 Android ExerciseGuideCatalog / ExerciseFamilies 同源
# ---------------------------------------------------------------------------

FEATURED_NAMES = {row[0] for row in catalog.EXERCISES if len(row) > 6 and row[6]}

GUIDE_INDEX = [
    {
        "name": g["name"],
        "en": g["en"],
        "aliases": g["aliases"],
        "part": g["part"],
        "equipment": g["equipment"],
        "pattern": g["pattern"],
        "pose": g["pose"],
        "level": g["level"],
        "rest": g["rest"],
        "primary": g["primary"],
        "secondary": g["secondary"],
        "featured": g["name"] in FEATURED_NAMES,
    }
    for g in catalog.GUIDES.values()
]


@router.get("/guide-catalog")
def guide_catalog():
    """轻量索引（不含长文本），前端一次拉取即可做全局搜索与姿势动画。"""
    return {
        "version": catalog.CATALOG_VERSION,
        "count": len(GUIDE_INDEX),
        "poses": catalog.POSE_FRAMES,
        "index": GUIDE_INDEX,
    }


def _fallback_guide(name: str, part: str, equipment: str) -> dict:
    """自建动作：按部位挑一个同模式的通用要领，保证示范页不会出现空白。"""
    base = next((g for g in catalog.GUIDES.values() if g["part"] == part), None)
    if base is None:
        base = next(iter(catalog.GUIDES.values()))
    g = dict(base)
    g["name"] = name
    g["en"] = ""
    g["aliases"] = []
    g["part"] = part
    g["equipment"] = equipment
    g["note"] = "自建动作"
    g["summary"] = (
        f"自建动作：以下为按「{base['pattern']}」模式生成的通用动作要领，"
        "可在新建动作时补充备注。"
    )
    return g


@router.get("/guide")
def guide(name: str, part: str = "其他", equipment: str = "其他"):
    """单个动作的完整示范内容：步骤 / 要领 / 错误 / 呼吸 / 安全 / 组次 / 进退阶。"""
    found = catalog.GUIDES.get(name)
    custom = found is None
    g = dict(found) if found else _fallback_guide(name, part, equipment)
    same_pose = [x["name"] for x in catalog.GUIDES.values()
                 if x["name"] != name and x["pose"] == g["pose"]]
    same_part = [x["name"] for x in catalog.GUIDES.values()
                 if x["name"] != name and x["part"] == g["part"]]
    related = []
    for n in same_pose + same_part:
        if n not in related:
            related.append(n)
        if len(related) >= 8:
            break
    return {
        "guide": g,
        "custom": custom,
        "related": related,
        "poseFrames": catalog.POSE_FRAMES.get(g["pose"]),
    }


# ---------------------------------------------------------------------------
# 趋势与导出（对齐 Android 历史页 TrendChart 与我的页 BackupManager）
# ---------------------------------------------------------------------------

@router.get("/trend")
def trend(days: int = 30):
    span = max(7, min(days, 30))
    today = date.today()
    dates = [(today - timedelta(days=i)).isoformat() for i in range(span - 1, -1, -1)]
    buckets = {d: {"date": d, "volume": 0.0, "kcal": 0.0,
                   "intake": 0.0, "weight": None} for d in dates}
    with conn() as c:
        library = {e["name"]: e for e in repos.exercises(c)}
        logs = [dict(r) for r in c.execute(
            "SELECT * FROM exercise_log WHERE date >= ? ORDER BY date ASC, id ASC",
            (dates[0],)).fetchall()]
        food_rows = [dict(r) for r in c.execute(
            "SELECT * FROM food_log WHERE date >= ? ORDER BY date ASC, id ASC",
            (dates[0],)).fetchall()]
        weight_rows = [dict(r) for r in c.execute(
            "SELECT * FROM weight_log WHERE date >= ? ORDER BY date ASC, loggedAt ASC",
            (dates[0],)).fetchall()]

    by_exercise: dict[str, list[dict]] = {}
    for log in logs:
        b = buckets.get(log["date"])
        if b is None:
            continue
        b["volume"] += calc.set_volume(log["weightKg"], log["reps"])
        by_exercise.setdefault((log["date"], log["exerciseName"]), []).append(log)
    for (day, exercise_name), group in by_exercise.items():
        category = library.get(exercise_name, {}).get("category", catalog.CATEGORY_COMPOUND)
        buckets[day]["kcal"] += calc.session_kcal(group, category)

    for row in food_rows:
        b = buckets.get(row["date"])
        if b is None:
            continue
        factor = calc.basis_factor(row["quantity"], row["measureType"])
        b["intake"] += factor * row["caloriesPerBasis"]
    for row in weight_rows:
        b = buckets.get(row["date"])
        if b is not None:
            b["weight"] = row["weightKg"]

    return {"days": span, "trend": [buckets[d] for d in dates]}


def _csv_response(headers: list[str], rows: list[list], filename: str) -> Response:
    buf = io.StringIO()
    writer = csv.writer(buf)
    writer.writerow(headers)
    writer.writerows(rows)
    # BOM 让 Excel 直接以 UTF-8 打开中文不乱码
    content = "\ufeff" + buf.getvalue()
    return Response(
        content=content.encode("utf-8"),
        media_type="text/csv; charset=utf-8",
        headers={"Content-Disposition": f'attachment; filename="{filename}"'},
    )


@router.get("/export")
def export(kind: str = "training"):
    """把数据导出成 CSV，或直接下载完整 SQLite 单文件。"""
    if kind == "database":
        with conn() as c:
            c.execute("PRAGMA wal_checkpoint(TRUNCATE)")
        return Response(
            content=db.DB_PATH.read_bytes(),
            media_type="application/octet-stream",
            headers={"Content-Disposition": 'attachment; filename="fitness_agent.db"'},
        )
    with conn() as c:
        if kind == "diet":
            rows = [dict(r) for r in c.execute(
                "SELECT * FROM food_log ORDER BY date ASC, id ASC").fetchall()]
            factor = lambda r: calc.basis_factor(r["quantity"], r["measureType"])
            return _csv_response(
                ["日期", "餐次", "食物", "数量", "单位", "热量kcal", "蛋白g", "碳水g", "脂肪g", "记录时间"],
                [[r["date"], catalog.meal_label(r["mealType"]), r["foodName"], r["quantity"],
                  r["unitName"] or ("份" if r["measureType"] == "count" else "g"),
                  round(factor(r) * r["caloriesPerBasis"], 1),
                  round(factor(r) * r["proteinPerBasis"], 1),
                  round(factor(r) * r["carbsPerBasis"], 1),
                  round(factor(r) * r["fatPerBasis"], 1), r["loggedAt"]] for r in rows],
                "fitness-agent-diet.csv",
            )
        if kind == "wellness":
            rows = []
            for r in c.execute("SELECT * FROM weight_log ORDER BY date ASC, loggedAt ASC"):
                rows.append(["体重", r["date"], r["weightKg"], "kg", r["loggedAt"]])
            for r in c.execute("SELECT * FROM water_log ORDER BY date ASC, loggedAt ASC"):
                rows.append(["饮水", r["date"], r["amountMl"], "ml", r["loggedAt"]])
            return _csv_response(["类别", "日期", "数值", "单位", "记录时间"], rows,
                                 "fitness-agent-wellness.csv")
        if kind == "training":
            rows = [dict(r) for r in c.execute(
                "SELECT * FROM exercise_log ORDER BY date ASC, id ASC").fetchall()]
            return _csv_response(
                ["日期", "动作", "组序", "重量kg", "次数", "自重", "容量kg", "会话ID", "记录时间"],
                [[r["date"], r["exerciseName"], r["setNumber"], r["weightKg"], r["reps"],
                  "是" if r["isBodyweight"] else "否",
                  round(calc.set_volume(r["weightKg"], r["reps"]), 1),
                  r["sessionId"], r["createdAt"]] for r in rows],
                "fitness-agent-training.csv",
            )
    raise HTTPException(status_code=400, detail="不支持的导出类型")
