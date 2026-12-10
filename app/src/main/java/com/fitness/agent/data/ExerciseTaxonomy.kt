package com.fitness.agent.data

/** 动作库部位分类。字符串直接入库，避免枚举迁移成本；子部位仅用于侧栏二级项。 */
object BodyPart {
    /** 侧栏「全部」伪部位：ViewModel 识别后不做部位过滤。 */
    const val ALL = "全部"
    const val CHEST = "胸"
    const val BACK = "背"
    const val LEGS = "腿"
    const val SHOULDERS = "肩"
    const val SERRATUS = "前锯肌"
    const val TRAPS = "斜方肌"
    const val BICEPS = "二头"
    const val TRICEPS = "三头"
    const val CALVES = "小腿"
    const val FOREARMS = "前臂"
    const val NECK = "颈部"
    const val GLUTES = "臀部"
    const val FUNCTIONAL = "功能性"
    const val CORE_STABILITY = "核心稳定"
    const val ABS = "腹部"
    const val WARM_UP = "热身动作"
    const val STRETCH = "拉伸"
    const val MOBILITY = "灵活性"
    const val PLYOMETRIC = "爆发"
    const val OLYMPIC = "奥举"
    const val CARDIO = "有氧"
    const val SUPERSET = "超级组"
    const val OTHER = "其他"

    /** 侧栏项：part 为一级部位，subPart 非空时表示二级细分。 */
    data class Group(val label: String, val part: String, val subPart: String? = null)

    val groups = listOf(
        Group("全部", ALL),
        Group("胸", CHEST),
        Group("上胸", CHEST, "上胸"),
        Group("中下胸", CHEST, "中下胸"),
        Group("背", BACK),
        Group("腿", LEGS),
        Group("肩", SHOULDERS),
        Group("前锯肌", SERRATUS),
        Group("斜方肌", TRAPS),
        Group("二头", BICEPS),
        Group("三头", TRICEPS),
        Group("小腿", CALVES),
        Group("前臂", FOREARMS),
        Group("颈部", NECK),
        Group("臀部", GLUTES),
        Group("腹部", ABS),
        Group("核心稳定", CORE_STABILITY),
        Group("功能性", FUNCTIONAL),
        Group("爆发", PLYOMETRIC),
        Group("奥举", OLYMPIC),
        Group("有氧", CARDIO),
        Group("热身动作", WARM_UP),
        Group("拉伸", STRETCH),
        Group("灵活性", MOBILITY),
        Group("超级组", SUPERSET),
    )

    /** 一级部位（不含二级细分），用于新建动作下拉与统计。 */
    val primaryParts = listOf(
        CHEST, BACK, LEGS, SHOULDERS, BICEPS, TRICEPS, CALVES, FOREARMS, NECK,
        GLUTES, ABS, CORE_STABILITY, SERRATUS, TRAPS, FUNCTIONAL, PLYOMETRIC,
        OLYMPIC, CARDIO, WARM_UP, STRETCH, MOBILITY, OTHER,
    )
}

/** 器械分类，决定动作库顶部的筛选芯片与分组标题顺序。 */
object Equipment {
    const val BARBELL = "杠铃"
    const val DUMBBELL = "哑铃"
    const val KETTLEBELL = "壶铃"
    const val CABLE = "绳索"
    const val MACHINE = "器械"
    const val SMITH = "史密斯"
    const val BODYWEIGHT = "自重"
    const val OTHER = "其他"

    val ordered = listOf(BARBELL, DUMBBELL, KETTLEBELL, CABLE, MACHINE, SMITH, BODYWEIGHT, OTHER)
}

/** 餐次。food_log.mealType 存英文常量，展示层映射中文。 */
object MealType {
    const val BREAKFAST = "breakfast"
    const val LUNCH = "lunch"
    const val DINNER = "dinner"
    const val SNACK = "snack"

    val ordered = listOf(BREAKFAST, LUNCH, DINNER, SNACK)

    fun label(type: String): String = when (type) {
        BREAKFAST -> "早餐"
        LUNCH -> "午餐"
        DINNER -> "晚餐"
        SNACK -> "加餐"
        else -> "未分类"
    }
}
