package com.fitness.agent.data

import com.fitness.agent.domain.ActiveCoefficients
import com.fitness.agent.domain.TrainingCalculator
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteConfigTest {

    private val validJson = """
        {
          "schema": 1,
          "coefficientVersion": "v3-test",
          "compoundCoefficient": 0.01,
          "isolationCoefficient": 0.007,
          "setBaselineKcal": 6.0,
          "officialPlans": [
            {"name": "测试计划", "focus": "说明", "exerciseNames": ["深蹲", "卧推"]}
          ]
        }
    """.trimIndent()

    @After
    fun tearDown() {
        ActiveCoefficients.reset()
    }

    @Test
    fun parsesValidConfig() {
        val config = RemoteConfig.parse(validJson) ?: throw AssertionError("解析失败")
        assertEquals("v3-test", config.coefficientVersion)
        assertEquals(0.01, config.compound, 0.0)
        assertEquals(0.007, config.isolation, 0.0)
        assertEquals(6.0, config.setBaseline, 0.0)
        assertEquals(1, config.plans.size)
        assertEquals("测试计划", config.plans[0].name)
        assertEquals(listOf("深蹲", "卧推"), config.plans[0].exerciseNames)
    }

    @Test
    fun rejectsMalformedOrInvalidConfig() {
        assertNull(RemoteConfig.parse("not json"))
        assertNull(RemoteConfig.parse("{}"))
        assertNull(RemoteConfig.parse(validJson.replace("\"schema\": 1", "\"schema\": 2")))
        assertNull(RemoteConfig.parse(validJson.replace("\"compoundCoefficient\": 0.01", "\"compoundCoefficient\": -1")))
        assertNull(RemoteConfig.parse(validJson.replace("\"officialPlans\": [", "\"officialPlans\": [{\"name\":\"\",\"focus\":\"\",\"exerciseNames\":[]},")))
    }

    @Test
    fun localFallbackMatchesBuiltinConstants() {
        val local = RemoteConfigData.LOCAL
        assertEquals(TrainingCalculator.COEFFICIENT_VERSION, local.coefficientVersion)
        assertEquals(TrainingCalculator.DEFAULT_COMPOUND_COEFFICIENT, local.compound, 0.0)
        assertEquals(TrainingCalculator.DEFAULT_ISOLATION_COEFFICIENT, local.isolation, 0.0)
        assertEquals(TrainingCalculator.DEFAULT_SET_BASELINE_KCAL, local.setBaseline, 0.0)
        assertTrue(local.plans.isNotEmpty())
    }

    @Test
    fun activeCoefficientsUpdateAndReset() {
        ActiveCoefficients.update(0.02, 0.008, 7.0)
        assertEquals(0.02, ActiveCoefficients.compound, 0.0)
        assertEquals(0.008, ActiveCoefficients.isolation, 0.0)
        assertEquals(7.0, ActiveCoefficients.setBaseline, 0.0)

        ActiveCoefficients.update(-1.0, 0.008, 7.0)
        assertEquals(0.02, ActiveCoefficients.compound, 0.0)

        ActiveCoefficients.reset()
        assertEquals(TrainingCalculator.DEFAULT_COMPOUND_COEFFICIENT, ActiveCoefficients.compound, 0.0)
    }
}
