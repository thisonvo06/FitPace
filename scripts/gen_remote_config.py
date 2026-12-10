# -*- coding: utf-8 -*-
"""生成 App 可远程下发的轻量配置 data/remote_config.json。

只含高频变动项：消耗系数、官方计划。动作库与完整示范内容仍随包内置
（体积大、变动少），避免客户端做几十 MB 的增量同步。

用法：python scripts/gen_remote_config.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import catalog_data as D

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "data", "remote_config.json")

plans = [
    {"name": p[0], "focus": p[1], "exerciseNames": list(p[2])}
    for p in D.OFFICIAL_PLANS
]

payload = {
    "schema": 1,
    "coefficientVersion": "v2",
    "compoundCoefficient": D.COMPOUND_KCAL_PER_KG_REP,
    "isolationCoefficient": D.ISOLATION_KCAL_PER_KG_REP,
    "setBaselineKcal": D.SET_BASELINE_KCAL,
    "officialPlans": plans,
}

with open(OUT, "w", encoding="utf-8") as f:
    json.dump(payload, f, ensure_ascii=False, indent=2)
    f.write("\n")

print("[remote_config] %d plans, coefficients %.3f / %.3f / %.1f -> %s" % (
    len(plans), payload["compoundCoefficient"], payload["isolationCoefficient"],
    payload["setBaselineKcal"], OUT,
))
