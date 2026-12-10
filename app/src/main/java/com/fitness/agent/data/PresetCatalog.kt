// 由 scripts/gen_catalog.py 生成，请勿手工编辑。
package com.fitness.agent.data

import com.fitness.agent.domain.TrainingCalculator

/** 预置数据：动作库、官方计划、核心食物库。全部为本地常量，首次建库或迁移时落库。 */
object PresetCatalog {

    data class PresetExercise(
        val name: String,
        val bodyPart: String,
        val subBodyPart: String?,
        val equipment: String,
        val isolation: Boolean,
        val restSec: Int,
        val featured: Boolean = false,
        val bodyweightKg: Double = 60.0,
    ) {
        val category: String
            get() = if (isolation) TrainingCalculator.CATEGORY_ISOLATION else TrainingCalculator.CATEGORY_COMPOUND

        val kcalCoefficient: Double
            get() = if (isolation) {
                TrainingCalculator.DEFAULT_ISOLATION_COEFFICIENT
            } else {
                TrainingCalculator.DEFAULT_COMPOUND_COEFFICIENT
            }
    }

    /** 单一数据源：动作清单来自 [ExerciseGuideCatalog.metas]。 */
    val exercises: List<PresetExercise> = ExerciseGuideCatalog.metas.map { m ->
        val f = ExerciseFamilies.families.getValue(m.familyKey)
        PresetExercise(
            name = m.name,
            bodyPart = m.part,
            subBodyPart = m.subPart,
            equipment = m.equipment,
            isolation = !f.compound,
            restSec = f.restSeconds,
            featured = m.featured,
        )
    }

    data class OfficialPlan(
        val name: String,
        val focus: String,
        val exerciseNames: List<String>,
    )

    val officialPlans = listOf(
        OfficialPlan("推 · 胸肩三头", "卧推主项，累计 8 组", listOf("杠铃卧推", "上斜哑铃卧推", "哑铃推举", "侧平举", "三头下压")),
        OfficialPlan("拉 · 背二头", "硬拉 + 垂直拉，累计 7 组", listOf("硬拉", "引体向上", "坐姿绳索划船", "面拉", "杠铃弯举")),
        OfficialPlan("腿 · 下肢", "深蹲主项，累计 6 组", listOf("深蹲", "罗马尼亚硬拉", "腿举", "腿弯举", "站姿提踵")),
        OfficialPlan("全身 A · 基础复合", "五大主项，适合每周 2–3 练", listOf("深蹲", "杠铃卧推", "杠铃划船", "实力推", "平板支撑")),
        OfficialPlan("全身 B · 单侧与后链", "纠正左右差 + 髋铰链", listOf("保加利亚分腿蹲", "单臂哑铃划船", "杠铃臀推", "高脚杯深蹲", "死虫式")),
        OfficialPlan("上肢 · 推拉均衡", "每推一次补一次拉，保护肩", listOf("哑铃卧推", "高位下拉", "坐姿哑铃推举", "单臂绳索划船", "面拉", "锤式弯举", "绳索下压")),
        OfficialPlan("臀腿 · 后链专项", "臀腘主导，兼顾核心", listOf("杠铃臀推", "罗马尼亚硬拉", "坐姿腿弯举", "髋外展", "北欧腿弯举", "Pallof 抗旋转推")),
        OfficialPlan("新手入门 · 器械安全", "固定轨迹建立发力感", listOf("器械推胸", "高位下拉", "器械划船", "腿举", "腿屈伸", "器械推肩", "卷腹")),
        OfficialPlan("家庭自重 · 无器械", "随时可练的全身回路", listOf("俯卧撑", "澳式引体", "高脚杯深蹲", "反向箭步蹲", "派克俯卧撑", "平板支撑", "登山跑")),
        OfficialPlan("核心与肩健康", "抗动优先 + 肩袖维护", listOf("平板支撑", "死虫式", "鸟狗式", "Pallof 抗旋转推", "弹力带外旋", "面拉", "墙壁滑行")),
        OfficialPlan("爆发与体能", "低离心、高输出，安排在力量日之后", listOf("壶铃摆荡", "跳箱", "药球砸地", "战绳", "农夫行走")),
        OfficialPlan("热身与灵活性流程", "正式组前 8–12 分钟", listOf("开合跳", "猫牛式", "世界最伟大拉伸", "弹力带髋激活", "弹力带肩激活", "空杆热身组")),
        OfficialPlan("力量 5×5 · 主项", "三大项为主，每组 5 次", listOf("深蹲", "杠铃卧推", "杠铃划船", "硬拉", "实力推")),
    )

    data class PresetFood(
        val name: String,
        val kcal: Double,
        val protein: Double,
        val carbs: Double,
        val fat: Double,
        val measureType: String = MeasureType.WEIGHT,
        val unitName: String = "",
    )

    val foods = listOf(
        PresetFood("鸡胸肉（熟）", 165.0, 31.0, 0.0, 3.6, "weight", ""),
        PresetFood("鸡腿肉（去皮熟）", 185.0, 25.0, 0.0, 9.0, "weight", ""),
        PresetFood("鸡蛋（全）", 143.0, 12.6, 0.7, 9.5, "weight", ""),
        PresetFood("鸡蛋清", 52.0, 10.9, 0.7, 0.2, "weight", ""),
        PresetFood("鸡蛋黄", 322.0, 15.9, 3.6, 26.5, "weight", ""),
        PresetFood("水煮蛋（1个）", 72.0, 6.3, 0.4, 4.8, "count", "个"),
        PresetFood("牛肉（瘦）", 190.0, 26.0, 0.0, 9.0, "weight", ""),
        PresetFood("牛里脊", 155.0, 22.0, 0.0, 7.0, "weight", ""),
        PresetFood("猪里脊", 143.0, 20.2, 1.5, 6.3, "weight", ""),
        PresetFood("猪瘦肉", 180.0, 20.0, 0.0, 11.0, "weight", ""),
        PresetFood("火鸡胸（熟）", 135.0, 29.0, 0.0, 1.5, "weight", ""),
        PresetFood("三文鱼", 208.0, 20.0, 0.0, 13.0, "weight", ""),
        PresetFood("鳕鱼", 82.0, 18.0, 0.0, 0.7, "weight", ""),
        PresetFood("巴沙鱼", 90.0, 15.0, 0.0, 3.0, "weight", ""),
        PresetFood("虾仁", 99.0, 24.0, 0.2, 0.3, "weight", ""),
        PresetFood("金枪鱼（水浸）", 116.0, 26.0, 0.0, 0.8, "weight", ""),
        PresetFood("带鱼", 127.0, 17.7, 3.1, 4.9, "weight", ""),
        PresetFood("瘦火腿", 120.0, 18.0, 2.0, 4.0, "weight", ""),
        PresetFood("北豆腐", 116.0, 12.2, 4.2, 6.2, "weight", ""),
        PresetFood("南豆腐", 87.0, 6.2, 3.5, 5.0, "weight", ""),
        PresetFood("豆干", 155.0, 16.0, 6.0, 8.0, "weight", ""),
        PresetFood("腐竹（干）", 461.0, 44.0, 22.0, 22.0, "weight", ""),
        PresetFood("毛豆（熟）", 122.0, 11.0, 10.0, 5.0, "weight", ""),
        PresetFood("鹰嘴豆（熟）", 164.0, 8.9, 27.4, 2.6, "weight", ""),
        PresetFood("牛奶（全脂）", 65.0, 3.2, 4.8, 3.6, "weight", ""),
        PresetFood("脱脂牛奶", 34.0, 3.4, 5.0, 0.2, "weight", ""),
        PresetFood("希腊酸奶（无糖）", 59.0, 10.0, 3.6, 0.4, "weight", ""),
        PresetFood("奶酪（切达）", 403.0, 25.0, 1.3, 33.0, "weight", ""),
        PresetFood("乳清蛋白粉", 400.0, 80.0, 8.0, 6.0, "weight", ""),
        PresetFood("乳清蛋白（1勺）", 120.0, 24.0, 3.0, 1.5, "count", "勺"),
        PresetFood("米饭（熟）", 116.0, 2.6, 25.9, 0.3, "weight", ""),
        PresetFood("糙米饭（熟）", 112.0, 2.6, 23.0, 0.9, "weight", ""),
        PresetFood("白粥", 46.0, 1.1, 10.0, 0.2, "weight", ""),
        PresetFood("小米粥", 46.0, 1.4, 9.0, 0.4, "weight", ""),
        PresetFood("馒头", 223.0, 7.0, 47.0, 1.1, "weight", ""),
        PresetFood("全麦面包", 246.0, 9.7, 41.0, 3.4, "weight", ""),
        PresetFood("全麦面包（1片）", 74.0, 2.9, 12.3, 1.0, "count", "片"),
        PresetFood("白面包", 265.0, 9.0, 49.0, 3.2, "weight", ""),
        PresetFood("燕麦（干）", 389.0, 16.9, 66.0, 6.9, "weight", ""),
        PresetFood("玉米（煮）", 96.0, 3.4, 21.0, 1.5, "weight", ""),
        PresetFood("红薯", 86.0, 1.6, 20.0, 0.1, "weight", ""),
        PresetFood("紫薯", 82.0, 1.5, 19.0, 0.2, "weight", ""),
        PresetFood("土豆（蒸）", 77.0, 2.0, 17.0, 0.1, "weight", ""),
        PresetFood("意面（熟）", 158.0, 5.8, 31.0, 0.9, "weight", ""),
        PresetFood("荞麦面（熟）", 99.0, 5.1, 20.0, 0.1, "weight", ""),
        PresetFood("藜麦（熟）", 120.0, 4.4, 21.3, 1.9, "weight", ""),
        PresetFood("年糕", 155.0, 3.0, 34.0, 0.5, "weight", ""),
        PresetFood("米粉（熟）", 109.0, 1.8, 25.0, 0.2, "weight", ""),
        PresetFood("包子（猪肉）", 227.0, 8.0, 30.0, 8.0, "weight", ""),
        PresetFood("饺子（猪肉）", 240.0, 9.0, 28.0, 10.0, "weight", ""),
        PresetFood("西兰花", 34.0, 2.8, 7.0, 0.4, "weight", ""),
        PresetFood("生菜", 15.0, 1.4, 2.9, 0.2, "weight", ""),
        PresetFood("菠菜", 23.0, 2.9, 3.6, 0.4, "weight", ""),
        PresetFood("番茄", 18.0, 0.9, 3.9, 0.2, "weight", ""),
        PresetFood("黄瓜", 15.0, 0.7, 3.6, 0.1, "weight", ""),
        PresetFood("胡萝卜", 41.0, 0.9, 9.6, 0.2, "weight", ""),
        PresetFood("芦笋", 20.0, 2.2, 3.9, 0.1, "weight", ""),
        PresetFood("蘑菇", 22.0, 3.1, 3.3, 0.3, "weight", ""),
        PresetFood("青椒", 22.0, 1.0, 5.0, 0.2, "weight", ""),
        PresetFood("白菜", 17.0, 1.5, 3.2, 0.1, "weight", ""),
        PresetFood("香蕉", 93.0, 1.4, 22.0, 0.2, "weight", ""),
        PresetFood("苹果", 52.0, 0.3, 14.0, 0.2, "weight", ""),
        PresetFood("蓝莓", 57.0, 0.7, 14.0, 0.3, "weight", ""),
        PresetFood("橙子", 47.0, 0.9, 11.8, 0.1, "weight", ""),
        PresetFood("草莓", 32.0, 0.7, 7.7, 0.3, "weight", ""),
        PresetFood("猕猴桃", 61.0, 1.1, 14.7, 0.5, "weight", ""),
        PresetFood("牛油果", 160.0, 2.0, 8.5, 14.7, "weight", ""),
        PresetFood("葡萄", 69.0, 0.7, 18.0, 0.2, "weight", ""),
        PresetFood("西瓜", 30.0, 0.6, 7.6, 0.2, "weight", ""),
        PresetFood("混合坚果", 607.0, 20.0, 21.0, 54.0, "weight", ""),
        PresetFood("杏仁", 579.0, 21.0, 22.0, 50.0, "weight", ""),
        PresetFood("核桃", 654.0, 15.0, 14.0, 65.0, "weight", ""),
        PresetFood("花生酱", 588.0, 25.0, 20.0, 50.0, "weight", ""),
        PresetFood("橄榄油", 884.0, 0.0, 0.0, 100.0, "weight", ""),
        PresetFood("菜籽油", 884.0, 0.0, 0.0, 100.0, "weight", ""),
        PresetFood("黑巧克力（70%）", 546.0, 7.8, 46.0, 35.0, "weight", ""),
        PresetFood("蜂蜜", 304.0, 0.3, 82.0, 0.0, "weight", ""),
        PresetFood("白砂糖", 400.0, 0.0, 100.0, 0.0, "weight", ""),
        PresetFood("可乐", 43.0, 0.0, 10.6, 0.0, "weight", ""),
        PresetFood("无糖可乐", 0.3, 0.0, 0.0, 0.0, "weight", ""),
        PresetFood("运动饮料", 25.0, 0.0, 6.3, 0.0, "weight", ""),
        PresetFood("黑咖啡", 2.0, 0.2, 0.0, 0.0, "weight", ""),
        PresetFood("薯片", 536.0, 7.0, 53.0, 33.0, "weight", ""),
        PresetFood("蛋糕（奶油）", 350.0, 5.0, 40.0, 19.0, "weight", ""),
    )
}
