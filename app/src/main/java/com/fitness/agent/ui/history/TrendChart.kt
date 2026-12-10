package com.fitness.agent.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitness.agent.ui.theme.Blue
import com.fitness.agent.ui.theme.BlueSoft
import com.fitness.agent.ui.theme.CardBg
import com.fitness.agent.ui.theme.FaintText
import com.fitness.agent.ui.theme.Ink
import com.fitness.agent.ui.theme.Line
import com.fitness.agent.ui.theme.SubText
import com.fitness.agent.ui.components.fmt0
import com.fitness.agent.ui.components.monthDayText

private enum class TrendMetric(val label: String, val unit: String) {
    VOLUME("训练容量", "kg"),
    BURN("运动消耗", "kcal"),
    INTAKE("饮食摄入", "kcal"),
    WEIGHT("体重", "kg"),
}

private fun DailyTrend.value(metric: TrendMetric): Double = when (metric) {
    TrendMetric.VOLUME -> volume
    TrendMetric.BURN -> kcal
    TrendMetric.INTAKE -> intake
    TrendMetric.WEIGHT -> weight ?: 0.0
}

/** 近 30 天趋势：本地聚合数据 + Canvas 柱状图，无第三方图表库、无网络依赖。 */
@Composable
fun TrendChart(trend: List<DailyTrend>) {
    var metric by remember { mutableStateOf(TrendMetric.VOLUME) }
    var days by remember { mutableIntStateOf(14) }
    val points = trend.takeLast(days)
    val hasData = points.any { it.value(metric) > 0.0 }
    val max = points.maxOfOrNull { it.value(metric) } ?: 0.0

    Surface(shape = RoundedCornerShape(20.dp), color = CardBg, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("趋势", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.width(10.dp))
                Text(
                    if (hasData) "峰值 ${fmt0(max)} ${metric.unit}" else "暂无数据",
                    fontSize = 11.sp,
                    color = SubText,
                )
                Spacer(Modifier.weight(1f))
                listOf(7, 14, 30).forEach { d ->
                    SmallChip("${d}天", days == d) { days = d }
                    Spacer(Modifier.width(4.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TrendMetric.entries.forEach { m ->
                    SmallChip(m.label, metric == m) { metric = m }
                }
            }
            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier.fillMaxWidth().height(132.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxWidth().height(132.dp)) {
                    val w = size.width
                    val h = size.height
                    val base = h - 18.dp.toPx()
                    drawLine(
                        color = Line,
                        start = Offset(0f, base),
                        end = Offset(w, base),
                        strokeWidth = 1.dp.toPx(),
                    )
                    if (points.isEmpty()) return@Canvas
                    val slot = w / points.size
                    val bar = (slot * 0.52f).coerceAtMost(18.dp.toPx())
                    val ceiling = max.coerceAtLeast(1.0).toFloat()
                    points.forEachIndexed { index, point ->
                        val v = point.value(metric).toFloat()
                        val ratio = if (metric == TrendMetric.WEIGHT && v > 0f) {
                            // 体重用相对区间展示，避免全部顶到同一高度
                            val minW = points.mapNotNull { it.weight }.filter { it > 0.0 }.minOrNull() ?: v.toDouble()
                            val spread = (ceiling - minW.toFloat()).coerceAtLeast(2f)
                            (0.25f + 0.75f * (v - minW.toFloat()) / spread).coerceIn(0f, 1f)
                        } else {
                            (v / ceiling).coerceIn(0f, 1f)
                        }
                        val x = slot * index + slot / 2f
                        val top = base - (base - 8.dp.toPx()) * ratio
                        drawLine(
                            color = if (v > 0f) Blue else BlueSoft,
                            start = Offset(x, base),
                            end = Offset(x, top),
                            strokeWidth = bar,
                            cap = StrokeCap.Round,
                        )
                    }
                }
                if (!hasData) {
                    Text("记录几天训练 / 饮食后这里会出现趋势", fontSize = 12.sp, color = FaintText)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    points.firstOrNull()?.let { monthDayText(it.date) } ?: "",
                    fontSize = 10.sp,
                    color = FaintText,
                )
                Text(
                    "按自然日聚合 · 本地计算",
                    fontSize = 10.sp,
                    color = FaintText,
                )
                Text(
                    points.lastOrNull()?.let { monthDayText(it.date) } ?: "",
                    fontSize = 10.sp,
                    color = FaintText,
                )
            }
        }
    }
}

@Composable
private fun SmallChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) Blue else Color.Transparent,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text,
            fontSize = 10.sp,
            color = if (selected) Color.White else SubText,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
        )
    }
}
