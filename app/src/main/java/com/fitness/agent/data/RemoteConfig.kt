package com.fitness.agent.data

import android.content.Context
import com.fitness.agent.BuildConfig
import com.fitness.agent.domain.ActiveCoefficients
import com.fitness.agent.domain.TrainingCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class RemotePlan(
    val name: String,
    val focus: String,
    val exerciseNames: List<String>,
)

data class RemoteConfigData(
    val coefficientVersion: String,
    val compound: Double,
    val isolation: Double,
    val setBaseline: Double,
    val plans: List<RemotePlan>,
) {
    companion object {
        /** 拉不到远程配置时的内置回退，内容与 PresetCatalog / TrainingCalculator 一致。 */
        val LOCAL = RemoteConfigData(
            coefficientVersion = TrainingCalculator.COEFFICIENT_VERSION,
            compound = TrainingCalculator.DEFAULT_COMPOUND_COEFFICIENT,
            isolation = TrainingCalculator.DEFAULT_ISOLATION_COEFFICIENT,
            setBaseline = TrainingCalculator.DEFAULT_SET_BASELINE_KCAL,
            plans = PresetCatalog.officialPlans.map {
                RemotePlan(it.name, it.focus, it.exerciseNames)
            },
        )
    }
}

/**
 * 轻量远程配置：只下发消耗系数与官方计划，动作库与示范内容仍随包内置。
 * 任何失败（未配置 / 网络异常 / 格式不对）都回退到 [RemoteConfigData.LOCAL]，
 * 不影响离线使用。
 */
object RemoteConfig {
    const val URL: String = BuildConfig.REMOTE_CONFIG_URL

    private const val PREF_NAME = "remote_config"
    private const val KEY_JSON = "json"

    fun isConfigured(): Boolean =
        URL.isNotBlank() && !URL.contains("example.com", ignoreCase = true)

    /** 启动时先用上次缓存生效，避免每次冷启动都退回内置值。 */
    fun restore(context: Context): Boolean {
        val text = cached(context) ?: return false
        val parsed = parse(text) ?: return false
        ActiveCoefficients.update(parsed.compound, parsed.isolation, parsed.setBaseline)
        return true
    }

    suspend fun refresh(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        val text = try {
            val conn = URL(URL).openConnection() as HttpURLConnection
            conn.connectTimeout = 5000
            conn.readTimeout = 5000
            conn.inputStream.use { it.bufferedReader(Charsets.UTF_8).readText() }
        } catch (t: Throwable) {
            return@withContext false
        }
        val parsed = parse(text) ?: return@withContext false
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, text)
            .apply()
        ActiveCoefficients.update(parsed.compound, parsed.isolation, parsed.setBaseline)
        true
    }

    fun current(context: Context): RemoteConfigData {
        val text = cached(context) ?: return RemoteConfigData.LOCAL
        return parse(text) ?: RemoteConfigData.LOCAL
    }

    private fun cached(context: Context): String? =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_JSON, null)

    /** 纯解析，便于 JVM 单测覆盖；非法内容一律返回 null。 */
    fun parse(text: String): RemoteConfigData? {
        return try {
            val root = JSONObject(text)
        if (root.optInt("schema") != 1) return null
        val compound = root.getDouble("compoundCoefficient")
        val isolation = root.getDouble("isolationCoefficient")
        val baseline = root.getDouble("setBaselineKcal")
        if (compound <= 0.0 || isolation <= 0.0 || baseline < 0.0) return null

        val arr = root.getJSONArray("officialPlans")
        val plans = (0 until arr.length()).map { i ->
            val p = arr.getJSONObject(i)
            val names = p.getJSONArray("exerciseNames")
            RemotePlan(
                name = p.getString("name"),
                focus = p.getString("focus"),
                exerciseNames = (0 until names.length()).map { n -> names.getString(n) },
            )
        }
        if (plans.isEmpty() || plans.any { it.name.isBlank() || it.exerciseNames.isEmpty() }) return null

        RemoteConfigData(
            coefficientVersion = root.optString("coefficientVersion", TrainingCalculator.COEFFICIENT_VERSION),
            compound = compound,
            isolation = isolation,
            setBaseline = baseline,
            plans = plans,
        )
        } catch (t: Throwable) {
            null
        }
    }
}
