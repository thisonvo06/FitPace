package com.fitness.agent.ui.library

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.fitness.agent.data.Equipment
import com.fitness.agent.data.ExerciseFamilies
import com.fitness.agent.data.PoseFrames
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 动作示范动画：灰黑解剖线条风，与 web 端 poseSvg 同一套绘制规则。
 * 肢体用「深灰描边 + 浅灰填充」双线叠加做出肉感，头颈补填充避免断头球，
 * 躯干加腹线 / 胸线分解。两帧之间往复插值，淡色为起始姿势。
 * 无图片 / 视频 / 网络依赖，也不引入外部素材版权。
 */
private val FigureOutline = Color(0xFF3C4450)
private val FigureFill = Color(0xFFEEF1F5)
private val GhostOutline = Color(0xFF8D96A3)
private val GhostFill = Color(0xFFECEFF3)
private val EnvironmentColor = Color(0xFF9AA2AC)
private val DetailColor = Color(0xFF8D96A3)

@Composable
fun ExercisePoseAnimation(
    poseKey: String,
    equipment: String,
    modifier: Modifier = Modifier,
    playing: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "exercisePose")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "poseProgress",
    )
    PoseCanvas(
        poseKey = poseKey,
        equipment = equipment,
        progress = if (playing) t else 0.5f,
        modifier = modifier,
        showGhost = true,
    )
}

/** 列表卡片用的静态姿势缩略图。 */
@Composable
fun PoseThumbnail(
    poseKey: String,
    equipment: String,
    modifier: Modifier = Modifier,
) {
    PoseCanvas(
        poseKey = poseKey,
        equipment = equipment,
        progress = 0.62f,
        modifier = modifier,
        showGhost = false,
    )
}

@Composable
private fun PoseCanvas(
    poseKey: String,
    equipment: String,
    progress: Float,
    modifier: Modifier,
    showGhost: Boolean,
) {
    val frames = ExerciseFamilies.poses[poseKey] ?: ExerciseFamilies.poses.getValue("press_flat")
    Canvas(modifier) {
        val s = size.minDimension
        val ox = (size.width - s) / 2f
        val oy = (size.height - s) / 2f
        val line = (s * 0.009f).coerceAtLeast(1.1f)

        drawEnvironment(frames, s, ox, oy, line)

        if (showGhost) {
            drawFigure(
                skeleton(frames.start, s, ox, oy),
                s, line,
                outline = GhostOutline.copy(alpha = 0.32f),
                fill = GhostFill.copy(alpha = 0.32f),
            )
        }
        val current = lerpFrames(frames.start, frames.end, progress)
        val k = skeleton(current, s, ox, oy)
        drawFigure(k, s, line, outline = FigureOutline, fill = FigureFill)
        drawDetail(k, s, ox, oy, line)
        drawEquipment(k, s, line, equipment)
        drawMotionArrow(frames, s, ox, oy, line)
    }
}

private fun lerpFrames(a: FloatArray, b: FloatArray, t: Float): FloatArray =
    FloatArray(a.size) { i -> a[i] + (b[i] - a[i]) * t }

private fun polar(from: Offset, length: Float, degrees: Float): Offset {
    val r = Math.toRadians(degrees.toDouble())
    return Offset(from.x + length * cos(r).toFloat(), from.y + length * sin(r).toFloat())
}

/** 左右肢体关于垂直轴镜像。 */
private fun mirror(degrees: Float): Float = 180f - degrees

private data class Skeleton(
    val hip: Offset,
    val shoulder: Offset,
    val head: Offset,
    val elbowL: Offset,
    val wristL: Offset,
    val elbowR: Offset,
    val wristR: Offset,
    val kneeL: Offset,
    val ankleL: Offset,
    val kneeR: Offset,
    val ankleR: Offset,
)

private fun skeleton(a: FloatArray, s: Float, ox: Float, oy: Float): Skeleton {
    val hip = Offset(a[0] * s + ox, a[1] * s + oy)
    val shoulder = polar(hip, s * 0.20f, a[2])
    val head = polar(shoulder, s * 0.095f, a[2])
    val elbowL = polar(shoulder, s * 0.115f, a[3])
    val wristL = polar(elbowL, s * 0.10f, a[4])
    val elbowR = polar(shoulder, s * 0.115f, mirror(a[3]))
    val wristR = polar(elbowR, s * 0.10f, mirror(a[4]))
    val kneeL = polar(hip, s * 0.13f, a[5])
    val ankleL = polar(kneeL, s * 0.13f, a[6])
    val kneeR = polar(hip, s * 0.13f, mirror(a[5]))
    val ankleR = polar(kneeR, s * 0.13f, mirror(a[6]))
    return Skeleton(hip, shoulder, head, elbowL, wristL, elbowR, wristR, kneeL, ankleL, kneeR, ankleR)
}

private data class Segment(val from: Offset, val to: Offset, val width: Float)

/** 与 web body() 完全相同的十段肢体，顺序也一致（第 6 段是颈部）。 */
private fun segments(k: Skeleton, s: Float): List<Segment> = listOf(
    Segment(k.shoulder, k.elbowR, s * 0.055f),
    Segment(k.elbowR, k.wristR, s * 0.042f),
    Segment(k.hip, k.kneeR, s * 0.078f),
    Segment(k.kneeR, k.ankleR, s * 0.052f),
    Segment(k.shoulder, k.hip, s * 0.115f),
    Segment(k.shoulder, k.head, s * 0.036f),
    Segment(k.shoulder, k.elbowL, s * 0.058f),
    Segment(k.elbowL, k.wristL, s * 0.045f),
    Segment(k.hip, k.kneeL, s * 0.082f),
    Segment(k.kneeL, k.ankleL, s * 0.055f),
)

/** 深灰描边 + 浅灰填充双线，关节靠圆头线帽自然衔接。 */
private fun DrawScope.drawFigure(
    k: Skeleton,
    s: Float,
    line: Float,
    outline: Color,
    fill: Color,
) {
    val segs = segments(k, s)
    segs.forEach { seg ->
        drawLine(outline, seg.from, seg.to, seg.width, StrokeCap.Round)
        val inner = (seg.width - line * 2.2f).coerceAtLeast(1f)
        drawLine(fill, seg.from, seg.to, inner, StrokeCap.Round)
    }
    // 头颈：填充圆先盖住脖子描边，再在下方补描边弧，避免出现断头球
    val h = k.head
    val neck = segs[5]
    val neckInner = (neck.width - line * 2.2f).coerceAtLeast(1f)
    drawLine(fill, neck.from, h, neckInner, StrokeCap.Round)
    drawCircle(
        color = fill,
        radius = s * 0.05f,
        center = h,
    )
    drawCircle(
        color = outline,
        radius = s * 0.05f,
        center = h,
        style = Stroke(width = line * 1.5f),
    )
}

/** 躯干解剖分割线：腹线 + 胸线。 */
private fun DrawScope.drawDetail(
    k: Skeleton,
    s: Float,
    ox: Float,
    oy: Float,
    line: Float,
) {
    val sh = k.shoulder
    val hip = k.hip
    drawLine(
        DetailColor.copy(alpha = 0.9f), sh, hip,
        line * 0.8f, StrokeCap.Round,
    )
    val dx = hip.x - sh.x
    val dy = hip.y - sh.y
    val len = sqrt(dx * dx + dy * dy).takeIf { it > 0f } ?: 1f
    val nx = -dy / len
    val ny = dx / len
    val cx = sh.x + dx * 0.28f
    val cy = sh.y + dy * 0.28f
    drawLine(
        DetailColor.copy(alpha = 0.9f),
        Offset(cx + nx * s * 0.05f, cy + ny * s * 0.05f),
        Offset(cx - nx * s * 0.05f, cy - ny * s * 0.05f),
        line * 0.7f, StrokeCap.Round,
    )
}

private fun DrawScope.drawEnvironment(
    frames: PoseFrames,
    s: Float,
    ox: Float,
    oy: Float,
    line: Float,
) {
    val color = EnvironmentColor.copy(alpha = 0.85f)
    fun p(x: Float, y: Float) = Offset(x * s + ox, y * s + oy)
    when (frames.prop) {
        "floor" -> drawLine(color, p(0.08f, 0.90f), p(0.92f, 0.90f), line * 1.3f, StrokeCap.Round)
        "bench" -> {
            drawLine(color, p(0.22f, 0.66f), p(0.82f, 0.66f), line * 2.4f, StrokeCap.Round)
            drawLine(color, p(0.30f, 0.67f), p(0.30f, 0.87f), line * 1.5f, StrokeCap.Round)
            drawLine(color, p(0.74f, 0.67f), p(0.74f, 0.87f), line * 1.5f, StrokeCap.Round)
        }
        "bar" -> drawLine(color, p(0.18f, 0.14f), p(0.82f, 0.14f), line * 1.9f, StrokeCap.Round)
        "bars" -> {
            drawLine(color, p(0.32f, 0.42f), p(0.32f, 0.88f), line * 1.7f, StrokeCap.Round)
            drawLine(color, p(0.68f, 0.42f), p(0.68f, 0.88f), line * 1.7f, StrokeCap.Round)
        }
        "cable" -> {
            drawCircle(color, s * 0.035f, p(0.72f, 0.16f), style = Stroke(width = line))
            drawLine(color, p(0.72f, 0.20f), p(0.72f, 0.72f), line * 1.1f, StrokeCap.Round)
        }
        "machine" -> {
            drawLine(color, p(0.16f, 0.20f), p(0.16f, 0.88f), line * 1.5f, StrokeCap.Round)
            drawLine(color, p(0.84f, 0.28f), p(0.84f, 0.88f), line * 1.5f, StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawEquipment(
    k: Skeleton,
    s: Float,
    line: Float,
    equipment: String,
) {
    val mid = Offset((k.wristL.x + k.wristR.x) / 2f, (k.wristL.y + k.wristR.y) / 2f)
    when (equipment) {
        Equipment.BARBELL, Equipment.SMITH -> {
            val dx = s * 0.30f
            drawLine(FigureOutline, Offset(mid.x - dx, mid.y), Offset(mid.x + dx, mid.y), line * 1.9f, StrokeCap.Round)
            listOf(-1f, 1f).forEach { sign ->
                val x = mid.x + sign * dx * 0.82f
                drawLine(
                    FigureOutline,
                    Offset(x, mid.y - s * 0.055f),
                    Offset(x, mid.y + s * 0.055f),
                    line * 2.1f, StrokeCap.Round,
                )
            }
        }
        Equipment.DUMBBELL -> {
            listOf(k.wristL, k.wristR).forEach { w ->
                drawLine(FigureOutline, Offset(w.x - s * 0.045f, w.y), Offset(w.x + s * 0.045f, w.y), line * 1.7f, StrokeCap.Round)
                drawLine(FigureOutline, Offset(w.x - s * 0.045f, w.y - s * 0.035f), Offset(w.x - s * 0.045f, w.y + s * 0.035f), line * 2.1f, StrokeCap.Round)
                drawLine(FigureOutline, Offset(w.x + s * 0.045f, w.y - s * 0.035f), Offset(w.x + s * 0.045f, w.y + s * 0.035f), line * 2.1f, StrokeCap.Round)
            }
        }
        Equipment.KETTLEBELL -> {
            drawCircle(
                FigureOutline,
                s * 0.055f,
                Offset(mid.x, mid.y + s * 0.06f),
                style = Stroke(width = line * 1.7f),
            )
        }
        Equipment.CABLE -> {
            drawLine(FigureOutline, mid, Offset(0.72f * s, 0.20f * s), line * 1.3f, StrokeCap.Round)
        }
        else -> Unit
    }
}

private fun DrawScope.drawMotionArrow(
    frames: PoseFrames,
    s: Float,
    ox: Float,
    oy: Float,
    line: Float,
) {
    val start = skeleton(frames.start, s, ox, oy)
    val end = skeleton(frames.end, s, ox, oy)
    val from = Offset((start.wristL.x + start.wristR.x) / 2f, (start.wristL.y + start.wristR.y) / 2f)
    val to = Offset((end.wristL.x + end.wristR.x) / 2f, (end.wristL.y + end.wristR.y) / 2f)
    val dx = to.x - from.x
    val dy = to.y - from.y
    val len = sqrt(dx * dx + dy * dy)
    if (len < s * 0.04f) return
    val ux = dx / len
    val uy = dy / len
    val tip = Offset(to.x + ux * s * 0.02f, to.y + uy * s * 0.02f)
    val color = FigureOutline.copy(alpha = 0.55f)
    drawLine(color, from, tip, line * 0.7f, StrokeCap.Round)
    val wing = s * 0.035f
    drawLine(
        color, tip,
        Offset(tip.x - ux * wing - uy * wing * 0.6f, tip.y - uy * wing + ux * wing * 0.6f),
        line * 0.7f, StrokeCap.Round,
    )
    drawLine(
        color, tip,
        Offset(tip.x - ux * wing + uy * wing * 0.6f, tip.y - uy * wing - ux * wing * 0.6f),
        line * 0.7f, StrokeCap.Round,
    )
}
