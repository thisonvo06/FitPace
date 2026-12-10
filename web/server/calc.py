"""训练容量与消耗估算，逐条对齐 Android 端 domain/TrainingCalculator.kt（系数版本 v2）。

v2 修正了 v1 的量级错误：v1 用 0.00045 kcal/(kg·次)，3200 kg 容量只算出 1.4 kcal，
与饮食 kcal 做净平衡时指标失效。v2 按机械功/人体效率重新标定，并加入每组基线，
推导与唯一数据源见 scripts/catalog_data.py 的「消耗估算系数」段。
"""

from . import catalog

COEFFICIENT_VERSION = catalog.COEFFICIENT_VERSION
FALLBACK_BODYWEIGHT_KG = 60.0

# 说明：v1/v2 曾预留 avg_rest_sec（≥90s 时做功项×0.95），但 4 处生产调用
# 从未传值，该分支形同虚设。本端已移除该参数；目录常量仍保留以兼容数据源
# 与另一端的同构结构，不参与计算。当前口径就是下面的公式，无隐藏修正。


def set_volume(weight_kg: float, reps: int) -> float:
    return weight_kg * reps


def exercise_volume(logs) -> float:
    return sum(set_volume(log["weightKg"], log["reps"]) for log in logs)


def session_kcal(logs, category: str) -> float:
    """kcal = TV × 系数 + 组数 × 每组基线（无隐藏的休息修正）。"""
    logs = list(logs)
    if not logs:
        return 0.0
    coefficient = (
        catalog.ISOLATION_COEFFICIENT
        if category == catalog.CATEGORY_ISOLATION
        else catalog.COMPOUND_COEFFICIENT
    )
    return exercise_volume(logs) * coefficient + len(logs) * catalog.SET_BASELINE_KCAL


def basis_factor(quantity: float, measure_type: str) -> float:
    """weight 按每 100g 换算，count 按个数换算，两者互不换算。"""
    return quantity if measure_type == catalog.MEASURE_COUNT else quantity / 100.0
