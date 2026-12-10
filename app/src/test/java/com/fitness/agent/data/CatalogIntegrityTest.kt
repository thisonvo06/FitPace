package com.fitness.agent.data

import com.fitness.agent.domain.TrainingCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 动作库单一数据源的完整性与一致性校验：防止扩充动作时出现漏项、重名或空示范。 */
class CatalogIntegrityTest {

    @Test
    fun catalogCoversHundredsOfExercises() {
        assertTrue("动作库应覆盖绝大多数常见健身动作", ExerciseGuideCatalog.totalCount >= 400)
        val names = ExerciseGuideCatalog.metas.map { it.name }
        assertEquals("动作名不得重复", names.size, names.toSet().size)
        assertEquals(PresetCatalog.exercises.size, names.size)
    }

    @Test
    fun everyExerciseHasCompleteGuide() {
        ExerciseGuideCatalog.metas.forEach { meta ->
            val guide = ExerciseGuideCatalog.guide(meta.name)
            assertEquals(meta.name, guide.name)
            assertTrue("${meta.name} 缺少英文名", guide.englishName.isNotBlank())
            assertTrue("${meta.name} 缺少目标肌群", guide.primary.isNotEmpty())
            assertTrue("${meta.name} 缺少动作步骤", guide.steps.size >= 3)
            assertTrue("${meta.name} 缺少关键要领", guide.cues.size >= 2)
            assertTrue("${meta.name} 缺少常见错误", guide.mistakes.size >= 2)
            assertTrue("${meta.name} 缺少呼吸说明", guide.breathing.isNotBlank())
            assertTrue("${meta.name} 缺少安全提示", guide.safety.isNotBlank())
            assertTrue("${meta.name} 缺少训练建议", guide.prescription.isNotBlank())
            assertTrue("${meta.name} 缺少进退阶", guide.progress.isNotBlank())
            assertTrue("${meta.name} 缺少简介", guide.summary.isNotBlank())
            assertTrue("${meta.name} 组间歇不合理", guide.restSeconds in 20..300)
        }
    }

    @Test
    fun everyPoseFrameIsDefinedAndValid() {
        ExerciseFamilies.families.values.forEach { family ->
            val frames = ExerciseFamilies.poses[family.pose]
            assertNotNull("${family.key} 的姿势 ${family.pose} 未定义", frames)
            assertEquals("${family.pose} 起始帧参数个数", 7, frames!!.start.size)
            assertEquals("${family.pose} 结束帧参数个数", 7, frames.end.size)
        }
    }

    @Test
    fun globalSearchCoversNamesEnglishAliasesAndMuscles() {
        assertTrue(ExerciseGuideCatalog.matches("杠铃卧推", "卧推"))
        assertTrue(ExerciseGuideCatalog.matches("杠铃卧推", "bench"))
        assertTrue(ExerciseGuideCatalog.matches("深蹲", "squat"))
        assertTrue(ExerciseGuideCatalog.matches("侧平举", "三角肌"))
        assertTrue(ExerciseGuideCatalog.matches("坐姿绳索划船", "绳索"))
        assertFalse(ExerciseGuideCatalog.matches("杠铃卧推", "完全不存在的词xyz"))
    }

    @Test
    fun officialPlansReferenceRealExercises() {
        val names = ExerciseGuideCatalog.metas.map { it.name }.toSet()
        assertTrue("官方计划应覆盖多种训练目标", PresetCatalog.officialPlans.size >= 10)
        PresetCatalog.officialPlans.forEach { plan ->
            assertTrue("${plan.name} 动作列表为空", plan.exerciseNames.isNotEmpty())
            plan.exerciseNames.forEach { exercise ->
                assertTrue("${plan.name} 引用了不存在的动作 $exercise", names.contains(exercise))
            }
        }
    }

    @Test
    fun foodCatalogMeetsPrdRange() {
        assertTrue("核心食物库应达到 PRD 的 50–100 种", PresetCatalog.foods.size in 50..100)
        val names = PresetCatalog.foods.map { it.name }
        assertEquals(names.size, names.toSet().size)
        PresetCatalog.foods.forEach { food ->
            assertTrue("${food.name} 热量为负", food.kcal >= 0)
            assertTrue("${food.name} 蛋白质为负", food.protein >= 0)
        }
    }

    @Test
    fun presetExercisesMatchGuideMetadata() {
        val guides = ExerciseGuideCatalog.metas.associateBy { it.name }
        PresetCatalog.exercises.forEach { preset ->
            val meta = guides[preset.name]
            assertNotNull(meta)
            assertEquals(preset.bodyPart, meta!!.part)
            assertEquals(preset.equipment, meta.equipment)
            assertEquals(preset.featured, meta.featured)
            val expected = if (preset.isolation) {
                TrainingCalculator.CATEGORY_ISOLATION
            } else {
                TrainingCalculator.CATEGORY_COMPOUND
            }
            assertEquals(expected, preset.category)
            assertEquals(
                if (preset.isolation) TrainingCalculator.DEFAULT_ISOLATION_COEFFICIENT
                else TrainingCalculator.DEFAULT_COMPOUND_COEFFICIENT,
                preset.kcalCoefficient,
                0.0,
            )
        }
    }

    @Test
    fun customExerciseFallsBackToGenericGuide() {
        val guide = ExerciseGuideCatalog.guide("我自己造的动作", BodyPart.CHEST, Equipment.DUMBBELL)
        assertTrue(guide.steps.isNotEmpty())
        assertTrue(guide.summary.contains("自建动作"))
        assertEquals(BodyPart.CHEST, guide.part)
    }
}
