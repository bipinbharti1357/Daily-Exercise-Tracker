package com.example.dailyexercisetracker.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate

/** The user's photo when there is one, otherwise a drawing chosen by the exercise's name. */
@Composable
fun ExercisePicture(name: String, imageName: String?, modifier: Modifier = Modifier) {
    if (imageName != null) StoredExerciseImage(imageName, modifier) else ExerciseIllustration(name, modifier)
}

@Composable
private fun ExerciseIllustration(name: String, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val pose = POSES[name.trim().lowercase()] ?: DUMBBELL
    Canvas(modifier.clip(MaterialTheme.shapes.small).background(colors.primaryContainer)) {
        val scale = size.minDimension / GRID
        translate((size.width - size.minDimension) / 2, (size.height - size.minDimension) / 2) {
            pose.body.forEach { drawLine(it, BODY_WIDTH, scale, colors.primary) }
            pose.head?.let { drawCircle(colors.primary, HEAD_RADIUS * scale, it * scale) }
            pose.accent.forEach { drawLine(it, ACCENT_WIDTH, scale, colors.tertiary) }
        }
    }
}

private fun DrawScope.drawLine(points: List<Offset>, width: Float, scale: Float, color: Color) {
    val path = Path().apply {
        moveTo(points.first().x * scale, points.first().y * scale)
        points.drop(1).forEach { lineTo(it.x * scale, it.y * scale) }
    }
    drawPath(path, color, style = Stroke(width * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** A figure on a [GRID] x [GRID] canvas. [accent] is equipment or a hint of movement. */
private class Pose(
    val head: Offset?,
    val body: List<List<Offset>>,
    val accent: List<List<Offset>> = emptyList(),
)

private const val GRID = 100f
private const val HEAD_RADIUS = 8f
private const val BODY_WIDTH = 7f
private const val ACCENT_WIDTH = 4.5f

/** Connected points given as x, y, x, y, ... */
private fun line(vararg xy: Int): List<Offset> =
    xy.toList().chunked(2) { (x, y) -> Offset(x.toFloat(), y.toFloat()) }

private val DUMBBELL = Pose(
    head = null,
    body = listOf(line(32, 34, 32, 66), line(68, 34, 68, 66), line(21, 42, 21, 58), line(79, 42, 79, 58)),
    accent = listOf(line(36, 50, 64, 50)),
)

/** Keys are the default exercises' names in lower case. */
private val POSES: Map<String, Pose> = mapOf(
    "stick" to Pose(
        head = Offset(50f, 19f),
        body = listOf(line(40, 88, 50, 60, 60, 88), line(50, 60, 50, 35), line(34, 50, 50, 35, 66, 50)),
        accent = listOf(line(16, 51, 84, 51)),
    ),
    "side stick" to Pose(
        head = Offset(62f, 25f),
        body = listOf(
            line(38, 88, 48, 62, 58, 88),
            line(48, 62, 58, 39),
            line(52, 9, 44, 27, 58, 39, 75, 36, 80, 19),
        ),
        accent = listOf(line(38, 5, 92, 22)),
    ),
    "upper stick" to Pose(
        head = Offset(50f, 27f),
        body = listOf(
            line(40, 89, 50, 64, 60, 89),
            line(50, 64, 50, 42),
            line(32, 12, 32, 30, 50, 42, 68, 30, 68, 12),
        ),
        accent = listOf(line(14, 11, 86, 11)),
    ),
    "plank" to Pose(
        head = Offset(19f, 47f),
        body = listOf(line(31, 55, 62, 65, 88, 76), line(31, 55, 31, 76, 16, 76)),
        accent = listOf(line(8, 86, 92, 86)),
    ),
    "push-ups" to Pose(
        head = Offset(18f, 37f),
        body = listOf(line(29, 46, 60, 61, 88, 76), line(29, 46, 29, 76)),
        accent = listOf(
            line(8, 86, 92, 86),
            line(66, 20, 66, 44),
            line(59, 27, 66, 20, 73, 27),
            line(59, 37, 66, 44, 73, 37),
        ),
    ),
    "squats" to Pose(
        head = Offset(50f, 24f),
        body = listOf(line(45, 38, 34, 62, 60, 62, 52, 84, 62, 84), line(45, 40, 74, 42)),
        accent = listOf(line(14, 92, 86, 92)),
    ),
    "jumping jacks" to Pose(
        head = Offset(50f, 20f),
        body = listOf(line(27, 86, 50, 60, 73, 86), line(50, 60, 50, 42), line(22, 16, 50, 42, 78, 16)),
        accent = listOf(line(17, 42, 14, 54, 17, 66), line(83, 42, 86, 54, 83, 66)),
    ),
    "walk" to Pose(
        head = Offset(53f, 18f),
        body = listOf(
            line(28, 82, 41, 72, 47, 56, 59, 68, 63, 84),
            line(47, 56, 51, 33),
            line(33, 53, 39, 42, 51, 34, 60, 46, 72, 46),
        ),
        accent = listOf(line(8, 92, 92, 92)),
    ),
    "stretching" to Pose(
        head = Offset(55f, 39f),
        body = listOf(line(46, 52, 26, 76, 82, 76, 84, 64), line(46, 52, 76, 62)),
        accent = listOf(line(8, 86, 92, 86)),
    ),
)
