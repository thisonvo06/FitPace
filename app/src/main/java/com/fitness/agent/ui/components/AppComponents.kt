package com.fitness.agent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitness.agent.data.Equipment
import com.fitness.agent.ui.theme.Blue
import com.fitness.agent.ui.theme.BlueSoft
import com.fitness.agent.ui.theme.CardBg
import com.fitness.agent.ui.theme.FaintText
import com.fitness.agent.ui.theme.Ink
import com.fitness.agent.ui.theme.Line
import com.fitness.agent.ui.theme.SubText
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = CardBg,
        ) {
            Column(Modifier.padding(16.dp), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = CardBg,
        ) {
            Column(Modifier.padding(16.dp), content = content)
        }
    }
}

@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
        trailing?.invoke(this)
    }
}

@Composable
fun PillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (selected) BlueSoft else CardBg,
        border = if (selected) null else BorderStroke(1.dp, Line),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Blue else SubText,
        )
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    strokeWidth: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = color.copy(alpha = 0.16f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke),
            )
            val clamped = progress.coerceIn(0f, 1f)
            if (clamped > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

@Composable
fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    valueColor: Color = Ink,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = valueColor)
            if (unit != null) {
                Text(
                    unit,
                    fontSize = 11.sp,
                    color = SubText,
                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp),
                )
            }
        }
        Text(label, fontSize = 11.sp, color = SubText, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
fun EmptyTip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().padding(vertical = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 13.sp, color = FaintText)
    }
}

@Composable
fun MutedTag(text: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(6.dp), color = Color(0xFFF2F3F5)) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontSize = 10.sp,
            color = SubText,
        )
    }
}

/**
 * 动作缩略图：用极简线稿替代商用插画，按器械区分轮廓，避免引入有版权风险的图片素材。
 */
@Composable
fun EquipmentGlyph(
    equipment: String,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF3B4048),
    strokeWidth: Dp = 2.dp,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
        val cx = w / 2f
        val cy = h / 2f

        when (equipment) {
            Equipment.BARBELL, Equipment.SMITH -> {
                drawLine(color, Offset(w * 0.1f, cy), Offset(w * 0.9f, cy), stroke.width, StrokeCap.Round)
                listOf(0.22f, 0.31f, 0.69f, 0.78f).forEach { x ->
                    drawLine(
                        color,
                        Offset(w * x, cy - h * 0.2f),
                        Offset(w * x, cy + h * 0.2f),
                        stroke.width,
                        StrokeCap.Round,
                    )
                }
            }

            Equipment.DUMBBELL -> {
                drawLine(color, Offset(w * 0.32f, cy), Offset(w * 0.68f, cy), stroke.width, StrokeCap.Round)
                listOf(0.3f, 0.7f).forEach { x ->
                    drawLine(
                        color,
                        Offset(w * x, cy - h * 0.2f),
                        Offset(w * x, cy + h * 0.2f),
                        stroke.width + 2.dp.toPx(),
                        StrokeCap.Round,
                    )
                }
            }

            Equipment.KETTLEBELL -> {
                drawCircle(
                    color,
                    radius = w * 0.2f,
                    center = Offset(cx, cy + h * 0.08f),
                    style = stroke,
                )
                drawArc(
                    color = color,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.14f, cy - h * 0.34f),
                    size = Size(w * 0.28f, h * 0.32f),
                    style = stroke,
                )
            }

            Equipment.CABLE -> {
                drawCircle(color, radius = w * 0.07f, center = Offset(w * 0.66f, h * 0.2f), style = stroke)
                drawLine(
                    color,
                    Offset(w * 0.66f, h * 0.27f),
                    Offset(w * 0.66f, h * 0.68f),
                    stroke.width,
                    StrokeCap.Round,
                )
                drawLine(
                    color,
                    Offset(w * 0.52f, h * 0.7f),
                    Offset(w * 0.8f, h * 0.7f),
                    stroke.width + 1.dp.toPx(),
                    StrokeCap.Round,
                )
            }

            Equipment.MACHINE -> {
                drawLine(
                    color,
                    Offset(w * 0.3f, h * 0.14f),
                    Offset(w * 0.3f, h * 0.86f),
                    stroke.width,
                    StrokeCap.Round,
                )
                drawLine(
                    color,
                    Offset(w * 0.7f, h * 0.3f),
                    Offset(w * 0.7f, h * 0.86f),
                    stroke.width,
                    StrokeCap.Round,
                )
                drawLine(
                    color,
                    Offset(w * 0.3f, h * 0.3f),
                    Offset(w * 0.7f, h * 0.3f),
                    stroke.width,
                    StrokeCap.Round,
                )
                drawLine(
                    color,
                    Offset(w * 0.3f, h * 0.62f),
                    Offset(w * 0.62f, h * 0.62f),
                    stroke.width,
                    StrokeCap.Round,
                )
            }

            Equipment.BODYWEIGHT -> {
                drawCircle(color, radius = w * 0.09f, center = Offset(cx, h * 0.24f), style = stroke)
                drawLine(color, Offset(cx, h * 0.34f), Offset(cx, h * 0.66f), stroke.width, StrokeCap.Round)
                drawLine(color, Offset(cx, h * 0.44f), Offset(cx - w * 0.18f, h * 0.58f), stroke.width, StrokeCap.Round)
                drawLine(color, Offset(cx, h * 0.44f), Offset(cx + w * 0.18f, h * 0.58f), stroke.width, StrokeCap.Round)
                drawLine(color, Offset(cx, h * 0.66f), Offset(cx - w * 0.14f, h * 0.86f), stroke.width, StrokeCap.Round)
                drawLine(color, Offset(cx, h * 0.66f), Offset(cx + w * 0.14f, h * 0.86f), stroke.width, StrokeCap.Round)
            }

            else -> {
                drawLine(color, Offset(w * 0.22f, cy), Offset(w * 0.78f, cy), stroke.width, StrokeCap.Round)
                drawCircle(color, radius = w * 0.14f, center = Offset(cx, cy), style = stroke)
            }
        }
    }
}

@Composable
fun HeaderTitle(text: String, subtitle: String? = null) {
    Column {
        Text(text, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
        if (subtitle != null) {
            Text(
                subtitle,
                fontSize = 13.sp,
                color = SubText,
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

fun fmt1(value: Double): String = String.format(Locale.CHINA, "%.1f", value)

fun fmt0(value: Double): String = String.format(Locale.CHINA, "%.0f", value)

fun fmtGoal(value: Double?): String =
    if (value == null || value <= 0.0) "--" else String.format(Locale.CHINA, "%.0f", value)

fun signed1(value: Double): String =
    (if (value >= 0) "+" else "") + String.format(Locale.CHINA, "%.1f", value)

/** 训练时长：不足 1 小时显示 m:ss，超过显示 h:mm:ss。 */
fun durationText(seconds: Long): String {
    val s = seconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) {
        String.format(Locale.CHINA, "%d:%02d:%02d", h, m, sec)
    } else {
        String.format(Locale.CHINA, "%d:%02d", m, sec)
    }
}

fun monthDayText(date: String): String = runCatching {
    LocalDate.parse(date).format(DateTimeFormatter.ofPattern("M月d日"))
}.getOrDefault(date)

fun weekdayText(date: String): String = runCatching {
    val d = LocalDate.parse(date)
    val names = arrayOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    names[d.dayOfWeek.value - 1]
}.getOrDefault("")
