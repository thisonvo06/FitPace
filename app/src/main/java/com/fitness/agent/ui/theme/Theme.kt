package com.fitness.agent.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Ink = Color(0xFF14161A)
val SubText = Color(0xFF8B919B)
val FaintText = Color(0xFFB4BAC4)
val Blue = Color(0xFF2B76F2)
val BlueSoft = Color(0xFFE9F0FE)
val PageBg = Color(0xFFF4F5F7)
val CardBg = Color(0xFFFFFFFF)
val Line = Color(0xFFEFF1F4)

val ProteinColor = Color(0xFFF2A93B)
val CarbColor = Color(0xFF7B8DF2)
val FatColor = Color(0xFFF37077)
val WaterColor = Color(0xFF3DBEB4)

/** web 端动作示范舞台背景（--art-top / --art-bottom）。 */
val FigureStageTop = Color(0xFFF8FAFC)
val FigureStageBottom = Color(0xFFECF1F7)

private val AppColors = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    primaryContainer = BlueSoft,
    onPrimaryContainer = Blue,
    background = PageBg,
    onBackground = Ink,
    surface = CardBg,
    onSurface = Ink,
    surfaceVariant = PageBg,
    onSurfaceVariant = SubText,
    outline = Line,
    outlineVariant = Line,
    error = FatColor,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FitnessTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColors,
        shapes = AppShapes,
        content = content,
    )
}
