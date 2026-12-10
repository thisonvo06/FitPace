# -*- coding: utf-8 -*-
"""从 scripts/catalog_data.py 生成 App / Web 两端代码与完整数据文件。

用法：python scripts/gen_catalog.py
生成物：
  data/exercise_catalog.json
  app/src/main/java/com/fitness/agent/data/ExerciseFamilies.kt
  app/src/main/java/com/fitness/agent/data/ExerciseGuideCatalog.kt
  app/src/main/java/com/fitness/agent/data/PresetCatalog.kt
  web/server/catalog.py
"""
import json
import os
import sys
from collections import Counter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import catalog_data as D

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
APP_DATA = os.path.join(ROOT, "app", "src", "main", "java", "com", "fitness", "agent", "data")

VALID_PARTS = [
    "胸", "背", "腿", "肩", "二头", "三头", "小腿", "前臂", "颈部", "臀部",
    "功能性", "核心稳定", "腹部", "热身动作", "拉伸", "灵活性", "爆发",
    "奥举", "有氧", "斜方肌", "前锯肌", "超级组", "其他",
]
VALID_EQUIP = ["杠铃", "哑铃", "壶铃", "绳索", "器械", "史密斯", "自重", "其他"]
HARD_LEVEL = {"挑战": 3, "进阶": 2, "基础": 1, "入门": 0}


def die(msg):
    raise SystemExit("[catalog] 校验失败: " + msg)


# ---------------------------------------------------------------------------
# 解析与校验
# ---------------------------------------------------------------------------
def parse_exercises():
    rows = []
    part, sub = None, None
    for lineno, raw in enumerate(D.EXERCISE_SECTIONS.strip().splitlines(), 1):
        line = raw.strip()
        if not line:
            continue
        if line.startswith("## "):
            seg = line[3:].split("|")
            part = seg[0].strip()
            sub = (seg[1].strip() or None) if len(seg) > 1 else None
            if part not in VALID_PARTS:
                die("第 %d 行部位无效: %s" % (lineno, part))
            continue
        if part is None:
            die("第 %d 行缺少分组头: %s" % (lineno, line))
        cols = [c.strip() for c in line.split("|")]
        if len(cols) < 5:
            die("第 %d 行字段不足: %s" % (lineno, line))
        name, en, alias_s, equip, fam = cols[:5]
        note = cols[5] if len(cols) > 5 else ""
        if not name or not en:
            die("第 %d 行名称缺失" % lineno)
        if equip not in VALID_EQUIP:
            die("第 %d 行器械无效: %s (%s)" % (lineno, equip, name))
        if fam not in D.FAMILIES:
            die("第 %d 行动作族不存在: %s (%s)" % (lineno, fam, name))
        aliases = [] if alias_s in ("", "-") else [a.strip() for a in alias_s.split(",") if a.strip()]
        rows.append(dict(name=name, en=en, aliases=aliases, part=part, sub=sub,
                         equipment=equip, family=fam, note=note.replace("@", "").strip()))
    dup = [n for n, c in Counter(r["name"] for r in rows).items() if c > 1]
    if dup:
        die("动作名重复: %s" % ", ".join(dup))
    return rows


def level_for(row, family):
    base = family["level"]
    hard_words = ("单臂", "单侧", "悬垂", "倒立", "爆发", "跳", "过顶", "泽奇", "北欧",
                  "哥本哈根", "手枪", "龙旗", "风车", "土耳其", "抓举", "挺举", "高翻",
                  "赤字", "L 坐", "健腹轮", "Pallof", "负重", "粗杆", "颈桥", "连续")
    if base == "挑战":
        return base
    if any(w in row["name"] for w in hard_words):
        return "挑战" if base in ("进阶", "挑战") else "进阶"
    return base


def build_guides(rows):
    guides = []
    for r in rows:
        f = D.FAMILIES[r["family"]]
        g = dict(
            name=r["name"], en=r["en"], aliases=r["aliases"], part=r["part"],
            sub=r["sub"], equipment=r["equipment"], family=r["family"],
            note=r["note"], pattern=f["pattern"], pose=f["pose"],
            compound=bool(f["compound"]), rest=int(f["rest"]),
            level=level_for(r, f), primary=list(f["primary"]),
            secondary=list(f["secondary"]), summary=f["summary"],
            steps=list(f["steps"]), cues=list(f["cues"]), mistakes=list(f["mistakes"]),
            breathing=f["breathing"], safety=f["safety"],
            prescription=f["prescription"], progress=f["progress"],
            featured=r["name"] in D.FEATURED,
        )
        guides.append(g)
    return guides


def validate(guides):
    names = {g["name"] for g in guides}
    for plan in D.OFFICIAL_PLANS:
        for ex in plan[2]:
            if ex not in names:
                die("官方计划「%s」引用了不存在的动作: %s" % (plan[0], ex))
    for n in D.FEATURED:
        if n not in names:
            die("精选名单引用了不存在的动作: %s" % n)
    for g in guides:
        if not g["steps"] or not g["cues"] or not g["mistakes"]:
            die("动作示范内容不完整: %s" % g["name"])
        if g["pose"] not in D.POSES:
            die("动作姿势未定义: %s -> %s" % (g["name"], g["pose"]))
    print("[catalog] 动作 %d 个 / 动作族 %d 个 / 姿势 %d 组 / 食物 %d 种 / 官方计划 %d 套"
          % (len(guides), len(D.FAMILIES), len(D.POSES), len(D.FOODS), len(D.OFFICIAL_PLANS)))
    by_part = Counter(g["part"] for g in guides)
    print("[catalog] 部位分布: " + ", ".join("%s %d" % (k, v) for k, v in by_part.most_common()))


# ---------------------------------------------------------------------------
# Kotlin 代码生成
# ---------------------------------------------------------------------------
def ks(s):
    return '"' + str(s).replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$").replace("\n", " ") + '"'


def kf(v):
    """Kotlin Double 字面量：整数也必须带 .0。"""
    s = "%g" % v
    return s if ("." in s or "e" in s) else s + ".0"


def klist(items):
    if not items:
        return "emptyList()"
    return "listOf(" + ", ".join(ks(x) for x in items) + ")"


def gen_families_kt():
    lines = [
        "// 由 scripts/gen_catalog.py 生成，请勿手工编辑。",
        "package com.fitness.agent.data",
        "",
        "/** 动作族示范内容：按动作模式复用的专业讲解。 */",
        "data class ExerciseFamily(",
        "    val key: String,",
        "    val pattern: String,",
        "    val pose: String,",
        "    val compound: Boolean,",
        "    val restSeconds: Int,",
        "    val level: String,",
        "    val primary: List<String>,",
        "    val secondary: List<String>,",
        "    val summary: String,",
        "    val steps: List<String>,",
        "    val cues: List<String>,",
        "    val mistakes: List<String>,",
        "    val breathing: String,",
        "    val safety: String,",
        "    val prescription: String,",
        "    val progress: String,",
        ")",
        "",
        "/** 示范动画骨架：两帧关节角度，右肢自动镜像。 */",
        "data class PoseFrames(",
        "    val start: FloatArray,",
        "    val end: FloatArray,",
        "    val prop: String,",
        ")",
        "",
        "object ExerciseFamilies {",
        "    const val VERSION = %s" % ks(D.CATALOG_VERSION),
        "",
        "    val poses: Map<String, PoseFrames> = mapOf(",
    ]
    for key, p in D.POSES.items():
        def arr(a):
            return "floatArrayOf(" + ", ".join(("%g" % v) + "f" for v in a) + ")"
        lines.append("        %s to PoseFrames(%s, %s, %s)," % (ks(key), arr(p["start"]), arr(p["end"]), ks(p["prop"])))
    lines += ["    )", "", "    val families: Map<String, ExerciseFamily> = mapOf("]
    for key, f in D.FAMILIES.items():
        lines.append("        %s to ExerciseFamily(" % ks(key))
        lines.append("            key = %s, pattern = %s, pose = %s," % (ks(key), ks(f["pattern"]), ks(f["pose"])))
        lines.append("            compound = %s, restSeconds = %d, level = %s," %
                     ("true" if f["compound"] else "false", f["rest"], ks(f["level"])))
        lines.append("            primary = %s, secondary = %s," % (klist(f["primary"]), klist(f["secondary"])))
        lines.append("            summary = %s," % ks(f["summary"]))
        lines.append("            steps = %s," % klist(f["steps"]))
        lines.append("            cues = %s," % klist(f["cues"]))
        lines.append("            mistakes = %s," % klist(f["mistakes"]))
        lines.append("            breathing = %s, safety = %s," % (ks(f["breathing"]), ks(f["safety"])))
        lines.append("            prescription = %s, progress = %s," % (ks(f["prescription"]), ks(f["progress"])))
        lines.append("        ),")
    lines += [
        "    )",
        "",
        "    val fallbackByPart: Map<String, String> = mapOf(",
    ]
    for p, f in D.FALLBACK_BY_PART.items():
        lines.append("        %s to %s," % (ks(p), ks(f)))
    lines += ["    )", "}", ""]
    return "\n".join(lines)


def gen_guide_catalog_kt(guides):
    lines = [
        "// 由 scripts/gen_catalog.py 生成，请勿手工编辑。",
        "package com.fitness.agent.data",
        "",
        "import com.fitness.agent.domain.TrainingCalculator",
        "",
        "/** 单个动作的检索元数据。示范正文由 [ExerciseFamilies] 按 familyKey 提供。 */",
        "data class ExerciseMeta(",
        "    val name: String,",
        "    val englishName: String,",
        "    val aliases: List<String>,",
        "    val part: String,",
        "    val subPart: String?,",
        "    val equipment: String,",
        "    val familyKey: String,",
        "    val note: String,",
        "    val level: String,",
        "    val featured: Boolean,",
        ")",
        "",
        "/** 组装后的完整示范内容。 */",
        "data class ExerciseGuide(",
        "    val name: String,",
        "    val englishName: String,",
        "    val aliases: List<String>,",
        "    val part: String,",
        "    val equipment: String,",
        "    val level: String,",
        "    val pattern: String,",
        "    val pose: String,",
        "    val compound: Boolean,",
        "    val restSeconds: Int,",
        "    val primary: List<String>,",
        "    val secondary: List<String>,",
        "    val summary: String,",
        "    val steps: List<String>,",
        "    val cues: List<String>,",
        "    val mistakes: List<String>,",
        "    val breathing: String,",
        "    val safety: String,",
        "    val prescription: String,",
        "    val progress: String,",
        "    val note: String,",
        ")",
        "",
        "object ExerciseGuideCatalog {",
        "    val metas: List<ExerciseMeta> = listOf(",
    ]
    for g in guides:
        lines.append(
            "        ExerciseMeta(%s, %s, %s, %s, %s, %s, %s, %s, %s, %s)," % (
                ks(g["name"]), ks(g["en"]), klist(g["aliases"]), ks(g["part"]),
                ks(g["sub"]) if g["sub"] else "null", ks(g["equipment"]), ks(g["family"]),
                ks(g["note"]), ks(g["level"]), "true" if g["featured"] else "false",
            )
        )
    lines += [
        "    )",
        "",
        "    private val byName: Map<String, ExerciseMeta> = metas.associateBy { it.name }",
        "",
        "    val totalCount: Int get() = metas.size",
        "",
        "    fun meta(name: String): ExerciseMeta? = byName[name]",
        "",
        "    /** 任意动作都能拿到示范：预置动作走族内容，自建动作回退到通用模板。 */",
        "    fun guide(name: String, part: String = BodyPart.OTHER, equipment: String = Equipment.OTHER): ExerciseGuide {",
        "        val m = byName[name]",
        "        val key = m?.familyKey ?: (ExerciseFamilies.fallbackByPart[part] ?: \"bench\")",
        "        val f = ExerciseFamilies.families[key] ?: ExerciseFamilies.families.getValue(\"bench\")",
        "        val custom = m == null",
        "        return ExerciseGuide(",
        "            name = name,",
        "            englishName = m?.englishName ?: name,",
        "            aliases = m?.aliases ?: emptyList(),",
        "            part = m?.part ?: part,",
        "            equipment = m?.equipment ?: equipment,",
        "            level = m?.level ?: \"基础\",",
        "            pattern = f.pattern,",
        "            pose = f.pose,",
        "            compound = f.compound,",
        "            restSeconds = f.restSeconds,",
        "            primary = f.primary,",
        "            secondary = f.secondary,",
        "            summary = if (custom) \"自建动作：以下为按「${f.pattern}」模式生成的通用动作要领，可在新建动作时补充备注。\" else f.summary,",
        "            steps = f.steps, cues = f.cues, mistakes = f.mistakes,",
        "            breathing = f.breathing, safety = f.safety,",
        "            prescription = f.prescription, progress = f.progress,",
        "            note = m?.note ?: \"\",",
        "        )",
        "    }",
        "",
        "    /** 中文名 / 英文名 / 别名 / 肌群 / 部位 / 器械 / 动作模式的全局模糊搜索。 */",
        "    fun matches(name: String, query: String): Boolean {",
        "        val q = query.trim().lowercase()",
        "        if (q.isEmpty()) return true",
        "        val m = byName[name] ?: return name.contains(q, ignoreCase = true)",
        "        val f = ExerciseFamilies.families[m.familyKey]",
        "        return m.name.contains(q, ignoreCase = true) ||",
        "            m.englishName.lowercase().contains(q) ||",
        "            m.aliases.any { it.lowercase().contains(q) } ||",
        "            m.part.contains(q, ignoreCase = true) ||",
        "            (m.subPart?.contains(q, ignoreCase = true) == true) ||",
        "            m.equipment.contains(q, ignoreCase = true) ||",
        "            m.note.contains(q, ignoreCase = true) ||",
        "            (f?.pattern?.contains(q, ignoreCase = true) == true) ||",
        "            (f?.primary?.any { it.contains(q, ignoreCase = true) } == true) ||",
        "            (f?.secondary?.any { it.contains(q, ignoreCase = true) } == true)",
        "    }",
        "",
        "    fun related(name: String, limit: Int = 6): List<String> {",
        "        val m = byName[name] ?: return emptyList()",
        "        return metas.filter { it.name != name && it.part == m.part }",
        "            .sortedBy { if (it.familyKey == m.familyKey) 0 else 1 }",
        "            .take(limit).map { it.name }",
        "    }",
        "}",
        "",
    ]
    return "\n".join(lines)


def gen_preset_catalog_kt():
    lines = [
        "// 由 scripts/gen_catalog.py 生成，请勿手工编辑。",
        "package com.fitness.agent.data",
        "",
        "import com.fitness.agent.domain.TrainingCalculator",
        "",
        "/** 预置数据：动作库、官方计划、核心食物库。全部为本地常量，首次建库或迁移时落库。 */",
        "object PresetCatalog {",
        "",
        "    data class PresetExercise(",
        "        val name: String,",
        "        val bodyPart: String,",
        "        val subBodyPart: String?,",
        "        val equipment: String,",
        "        val isolation: Boolean,",
        "        val restSec: Int,",
        "        val featured: Boolean = false,",
        "        val bodyweightKg: Double = 60.0,",
        "    ) {",
        "        val category: String",
        "            get() = if (isolation) TrainingCalculator.CATEGORY_ISOLATION else TrainingCalculator.CATEGORY_COMPOUND",
        "",
        "        val kcalCoefficient: Double",
        "            get() = if (isolation) {",
        "                TrainingCalculator.DEFAULT_ISOLATION_COEFFICIENT",
        "            } else {",
        "                TrainingCalculator.DEFAULT_COMPOUND_COEFFICIENT",
        "            }",
        "    }",
        "",
        "    /** 单一数据源：动作清单来自 [ExerciseGuideCatalog.metas]。 */",
        "    val exercises: List<PresetExercise> = ExerciseGuideCatalog.metas.map { m ->",
        "        val f = ExerciseFamilies.families.getValue(m.familyKey)",
        "        PresetExercise(",
        "            name = m.name,",
        "            bodyPart = m.part,",
        "            subBodyPart = m.subPart,",
        "            equipment = m.equipment,",
        "            isolation = !f.compound,",
        "            restSec = f.restSeconds,",
        "            featured = m.featured,",
        "        )",
        "    }",
        "",
        "    data class OfficialPlan(",
        "        val name: String,",
        "        val focus: String,",
        "        val exerciseNames: List<String>,",
        "    )",
        "",
        "    val officialPlans = listOf(",
    ]
    for name, focus, exs in D.OFFICIAL_PLANS:
        lines.append("        OfficialPlan(%s, %s, %s)," % (ks(name), ks(focus), klist(exs)))
    lines += [
        "    )",
        "",
        "    data class PresetFood(",
        "        val name: String,",
        "        val kcal: Double,",
        "        val protein: Double,",
        "        val carbs: Double,",
        "        val fat: Double,",
        "        val measureType: String = MeasureType.WEIGHT,",
        "        val unitName: String = \"\",",
        "    )",
        "",
        "    val foods = listOf(",
    ]
    for name, kcal, p, c, f, mt, unit in D.FOODS:
        lines.append("        PresetFood(%s, %s, %s, %s, %s, %s, %s)," %
                     (ks(name), kf(kcal), kf(p), kf(c), kf(f), ks(mt), ks(unit)))
    lines += ["    )", "}", ""]
    return "\n".join(lines)


# ---------------------------------------------------------------------------
# Web 端 catalog.py
# ---------------------------------------------------------------------------
def pyrepr(v):
    """Python 字面量。必须用 repr 而不是 json.dumps：
    json.dumps 会输出 true/false/null，Python 无法解析。"""
    return repr(v)


def gen_web_catalog(guides):
    lines = [
        '"""由 scripts/gen_catalog.py 生成，请勿手工编辑。与 Android 端数据源一致。"""',
        "",
        "CATALOG_VERSION = %s" % pyrepr(D.CATALOG_VERSION),
        "CATEGORY_COMPOUND = \"compound\"",
        "CATEGORY_ISOLATION = \"isolation\"",
        "COEFFICIENT_VERSION = %s" % pyrepr(D.COEFFICIENT_VERSION),
        "COMPOUND_COEFFICIENT = %s" % kf(D.COMPOUND_KCAL_PER_KG_REP),
        "ISOLATION_COEFFICIENT = %s" % kf(D.ISOLATION_KCAL_PER_KG_REP),
        "SET_BASELINE_KCAL = %s" % kf(D.SET_BASELINE_KCAL),
        "REST_ADJUST_ABOVE_SEC = %d" % D.REST_ADJUST_ABOVE_SEC,
        "REST_ADJUST_FACTOR = %s" % kf(D.REST_ADJUST_FACTOR),
        "",
        "SOURCE_MANUAL = \"manual\"",
        "SOURCE_OCR = \"ocr\"",
        "SOURCE_PRESET = \"preset\"",
        "",
        "MEASURE_WEIGHT = \"weight\"",
        "MEASURE_COUNT = \"count\"",
        "",
        "BODY_PARTS = {",
    ]
    parts = [
        ("CHEST", "胸"), ("BACK", "背"), ("LEGS", "腿"), ("SHOULDERS", "肩"),
        ("SERRATUS", "前锯肌"), ("TRAPS", "斜方肌"), ("BICEPS", "二头"),
        ("TRICEPS", "三头"), ("CALVES", "小腿"), ("FOREARMS", "前臂"),
        ("NECK", "颈部"), ("GLUTES", "臀部"), ("FUNCTIONAL", "功能性"),
        ("CORE_STABILITY", "核心稳定"), ("ABS", "腹部"), ("WARM_UP", "热身动作"),
        ("STRETCH", "拉伸"), ("MOBILITY", "灵活性"), ("PLYOMETRIC", "爆发"),
        ("OLYMPIC", "奥举"), ("CARDIO", "有氧"), ("SUPERSET", "超级组"), ("OTHER", "其他"),
    ]
    for k, v in parts:
        lines.append("    %s: %s," % (pyrepr(k), pyrepr(v)))
    lines += ["}", "", "BODY_PART_GROUPS = [", "    (\"全部\", None, None),"]
    groups = [
        ("胸", "胸", None), ("上胸", "胸", "上胸"), ("中下胸", "胸", "中下胸"),
        ("背", "背", None), ("腿", "腿", None), ("肩", "肩", None),
        ("前锯肌", "前锯肌", None), ("斜方肌", "斜方肌", None),
        ("二头", "二头", None), ("三头", "三头", None), ("小腿", "小腿", None),
        ("前臂", "前臂", None), ("颈部", "颈部", None), ("臀部", "臀部", None),
        ("功能性", "功能性", None), ("核心稳定", "核心稳定", None),
        ("腹部", "腹部", None), ("热身动作", "热身动作", None), ("拉伸", "拉伸", None),
        ("灵活性", "灵活性", None), ("爆发", "爆发", None), ("奥举", "奥举", None),
        ("有氧", "有氧", None), ("超级组", "超级组", None),
    ]
    for label, part, sub in groups:
        lines.append("    (%s, %s, %s)," % (pyrepr(label), pyrepr(part), "None" if sub is None else pyrepr(sub)))
    lines += [
        "]", "",
        "EQUIPMENT_ORDERED = %s" % pyrepr(VALID_EQUIP), "",
        "MEAL_TYPES = [\"breakfast\", \"lunch\", \"dinner\", \"snack\"]",
        "MEAL_LABELS = {\"breakfast\": \"早餐\", \"lunch\": \"午餐\", \"dinner\": \"晚餐\", \"snack\": \"加餐\"}",
        "",
        "",
        "def meal_label(value: str) -> str:",
        "    return MEAL_LABELS.get(value, \"未分类\")",
        "",
        "",
        "# (name, bodyPart, subBodyPart, equipment, isolation, restSec, featured)",
        "EXERCISES = [",
    ]
    for g in guides:
        lines.append("    (%s, %s, %s, %s, %s, %d, %s)," % (
            pyrepr(g["name"]), pyrepr(g["part"]),
            "None" if g["sub"] is None else pyrepr(g["sub"]),
            pyrepr(g["equipment"]), "True" if not g["compound"] else "False",
            g["rest"], "True" if g["featured"] else "False"))
    lines += ["]", "", "# (name, focus, [exerciseNames])", "OFFICIAL_PLANS = ["]
    for name, focus, exs in D.OFFICIAL_PLANS:
        lines.append("    (%s, %s, %s)," % (pyrepr(name), pyrepr(focus), pyrepr(exs)))
    lines += ["]", "", "# (name, kcal, protein, carbs, fat, measureType, unitName)", "FOODS = ["]
    for f in D.FOODS:
        lines.append("    (%s, %g, %g, %g, %g, %s, %s)," %
                     (pyrepr(f[0]), f[1], f[2], f[3], f[4], pyrepr(f[5]), pyrepr(f[6])))
    lines += ["]", "", "# 示范内容：name -> guide（供 /api/guide 使用）", "GUIDES = {"]
    for g in guides:
        obj = {k: g[k] for k in ("name", "en", "aliases", "part", "equipment", "level",
                                  "pattern", "pose", "compound", "rest", "primary",
                                  "secondary", "summary", "steps", "cues", "mistakes",
                                  "breathing", "safety", "prescription", "progress", "note")}
        lines.append("    %s: %s," % (pyrepr(g["name"]), pyrepr(obj)))
    lines += ["}", "", "POSE_FRAMES = {"]
    for key, p in D.POSES.items():
        lines.append("    %s: {\"start\": %s, \"end\": %s, \"prop\": %s}," %
                     (pyrepr(key), pyrepr(list(p["start"])), pyrepr(list(p["end"])), pyrepr(p["prop"])))
    lines += ["}", ""]
    return "\n".join(lines)


def main():
    rows = parse_exercises()
    guides = build_guides(rows)
    validate(guides)

    os.makedirs(os.path.join(ROOT, "data"), exist_ok=True)
    data_obj = dict(
        version=D.CATALOG_VERSION, exerciseCount=len(guides),
        familyCount=len(D.FAMILIES), poseCount=len(D.POSES),
        poses=D.POSES, families=D.FAMILIES, exercises=guides,
        foods=[dict(name=f[0], kcal=f[1], protein=f[2], carbs=f[3], fat=f[4],
                    measureType=f[5], unitName=f[6]) for f in D.FOODS],
        officialPlans=[dict(name=p[0], focus=p[1], exerciseNames=p[2]) for p in D.OFFICIAL_PLANS],
    )
    def dump(path, text):
        with open(path, "w", encoding="utf-8", newline="\n") as fh:
            fh.write(text)
        print("[catalog] ->", os.path.relpath(path, ROOT))

    dump(os.path.join(ROOT, "data", "exercise_catalog.json"),
         json.dumps(data_obj, ensure_ascii=False, indent=2) + "\n")
    dump(os.path.join(APP_DATA, "ExerciseFamilies.kt"), gen_families_kt())
    dump(os.path.join(APP_DATA, "ExerciseGuideCatalog.kt"), gen_guide_catalog_kt(guides))
    dump(os.path.join(APP_DATA, "PresetCatalog.kt"), gen_preset_catalog_kt())
    dump(os.path.join(ROOT, "web", "server", "catalog.py"), gen_web_catalog(guides))
    print("[catalog] 完成")


if __name__ == "__main__":
    main()
