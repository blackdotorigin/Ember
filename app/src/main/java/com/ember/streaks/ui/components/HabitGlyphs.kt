package com.ember.streaks.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.ember.streaks.domain.model.HabitIcon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HabitGlyph(
    icon: HabitIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2.1f
) {
    when (icon) {
        HabitIcon.WATER -> WaterGlyph(tint = tint, modifier = modifier, strokeWidthDp = strokeWidthDp)
        HabitIcon.PILL -> PillGlyph(tint = tint, modifier = modifier, strokeWidthDp = strokeWidthDp)
        HabitIcon.STEPS -> StepsGlyph(tint = tint, modifier = modifier, strokeWidthDp = strokeWidthDp)
        HabitIcon.SUN -> SunGlyph(tint = tint, modifier = modifier, strokeWidthDp = strokeWidthDp)
        HabitIcon.BOOK -> BookGlyph(tint = tint, modifier = modifier, strokeWidthDp = strokeWidthDp)
        HabitIcon.MOON -> MoonGlyph(tint = tint, modifier = modifier, strokeWidthDp = strokeWidthDp)
        HabitIcon.HEART -> HeartGlyph(tint = tint, modifier = modifier, strokeWidthDp = strokeWidthDp)
        HabitIcon.BOLT -> BoltGlyph(tint = tint, modifier = modifier, strokeWidthDp = strokeWidthDp)
    }
}

@Composable
private fun WaterGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2.1f
) {
    Spacer(
        modifier = modifier
            .size(24.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = strokeWidthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val dropPath = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    cubicTo(
                        w * 0.50f, h * 0.12f,
                        w * 0.18f, h * 0.48f,
                        w * 0.18f, h * 0.63f
                    )
                    cubicTo(
                        w * 0.18f, h * 0.80f,
                        w * 0.32f, h * 0.90f,
                        w * 0.50f, h * 0.90f
                    )
                    cubicTo(
                        w * 0.68f, h * 0.90f,
                        w * 0.82f, h * 0.80f,
                        w * 0.82f, h * 0.63f
                    )
                    cubicTo(
                        w * 0.82f, h * 0.48f,
                        w * 0.50f, h * 0.12f,
                        w * 0.50f, h * 0.12f
                    )
                    close()
                }
                val sheenPath = Path().apply {
                    moveTo(w * 0.34f, h * 0.62f)
                    cubicTo(
                        w * 0.34f, h * 0.70f,
                        w * 0.39f, h * 0.75f,
                        w * 0.45f, h * 0.76f
                    )
                }
                val sheenStroke = Stroke(
                    width = (strokeWidthDp * 0.78f).dp.toPx(),
                    cap = StrokeCap.Round
                )
                onDrawBehind {
                    drawPath(dropPath, color = tint.copy(alpha = 0.14f))
                    drawPath(dropPath, color = tint, style = stroke)
                    drawPath(sheenPath, color = tint.copy(alpha = 0.75f), style = sheenStroke)
                }
            }
    )
}

@Composable
private fun PillGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2.1f
) {
    Spacer(
        modifier = modifier
            .size(24.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = strokeWidthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val pillW = w * 0.38f
                val pillH = h * 0.80f
                val topLeft = Offset((w - pillW) * 0.5f, (h - pillH) * 0.5f)
                val corner = CornerRadius(pillW * 0.5f, pillW * 0.5f)
                val halfPath = Path().apply {
                    moveTo(topLeft.x, h * 0.5f)
                    lineTo(topLeft.x + pillW, h * 0.5f)
                    lineTo(topLeft.x + pillW, topLeft.y + pillH - pillW * 0.5f)
                    cubicTo(
                        topLeft.x + pillW, topLeft.y + pillH,
                        topLeft.x, topLeft.y + pillH,
                        topLeft.x, topLeft.y + pillH - pillW * 0.5f
                    )
                    close()
                }
                onDrawBehind {
                    rotate(degrees = 42f, pivot = center) {
                        drawPath(halfPath, color = tint.copy(alpha = 0.22f))
                        drawRoundRect(
                            color = tint,
                            topLeft = topLeft,
                            size = Size(pillW, pillH),
                            cornerRadius = corner,
                            style = stroke
                        )
                        drawLine(
                            color = tint,
                            start = Offset(topLeft.x, h * 0.5f),
                            end = Offset(topLeft.x + pillW, h * 0.5f),
                            strokeWidth = stroke.width,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
    )
}

@Composable
private fun StepsGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2.1f
) {
    Spacer(
        modifier = modifier
            .size(24.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = (strokeWidthDp * 0.92f).dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val soleW = w * 0.25f
                val soleH = h * 0.37f
                val heelSize = w * 0.16f
                onDrawBehind {
                    // Left foot (lower)
                    rotate(degrees = -12f, pivot = Offset(w * 0.31f, h * 0.62f)) {
                        drawOval(
                            color = tint.copy(alpha = 0.18f),
                            topLeft = Offset(w * 0.185f, h * 0.36f),
                            size = Size(soleW, soleH)
                        )
                        drawOval(
                            color = tint,
                            topLeft = Offset(w * 0.185f, h * 0.36f),
                            size = Size(soleW, soleH),
                            style = stroke
                        )
                        drawCircle(
                            color = tint,
                            radius = heelSize * 0.5f,
                            center = Offset(w * 0.32f, h * 0.82f)
                        )
                    }
                    // Right foot (higher stride)
                    rotate(degrees = 10f, pivot = Offset(w * 0.69f, h * 0.38f)) {
                        drawOval(
                            color = tint.copy(alpha = 0.18f),
                            topLeft = Offset(w * 0.565f, h * 0.12f),
                            size = Size(soleW, soleH)
                        )
                        drawOval(
                            color = tint,
                            topLeft = Offset(w * 0.565f, h * 0.12f),
                            size = Size(soleW, soleH),
                            style = stroke
                        )
                        drawCircle(
                            color = tint,
                            radius = heelSize * 0.5f,
                            center = Offset(w * 0.68f, h * 0.58f)
                        )
                    }
                }
            }
    )
}

@Composable
private fun SunGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2.1f
) {
    Spacer(
        modifier = modifier
            .size(24.dp)
            .drawWithCache {
                val r = size.minDimension * 0.5f
                val strokePx = strokeWidthDp.dp.toPx()
                val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                val coreR = r * 0.39f
                val rayStart = r * 0.64f
                val rayEnd = r * 0.86f
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val rays = Array(8) { index ->
                    val angle = index * (PI / 4.0)
                    val dx = cos(angle).toFloat()
                    val dy = sin(angle).toFloat()
                    Offset(cx + dx * rayStart, cy + dy * rayStart) to
                        Offset(cx + dx * rayEnd, cy + dy * rayEnd)
                }
                onDrawBehind {
                    drawCircle(color = tint.copy(alpha = 0.16f), radius = coreR, center = center)
                    drawCircle(color = tint, radius = coreR, center = center, style = stroke)
                    for ((start, end) in rays) {
                        drawLine(
                            color = tint,
                            start = start,
                            end = end,
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
    )
}

@Composable
private fun BookGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2.1f
) {
    Spacer(
        modifier = modifier
            .size(24.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = strokeWidthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val bookPath = Path().apply {
                    // Left page
                    moveTo(w * 0.50f, h * 0.28f)
                    cubicTo(
                        w * 0.38f, h * 0.18f,
                        w * 0.21f, h * 0.18f,
                        w * 0.12f, h * 0.24f
                    )
                    lineTo(w * 0.12f, h * 0.78f)
                    cubicTo(
                        w * 0.23f, h * 0.72f,
                        w * 0.39f, h * 0.73f,
                        w * 0.50f, h * 0.83f
                    )
                    // Right page
                    cubicTo(
                        w * 0.61f, h * 0.73f,
                        w * 0.77f, h * 0.72f,
                        w * 0.88f, h * 0.78f
                    )
                    lineTo(w * 0.88f, h * 0.24f)
                    cubicTo(
                        w * 0.79f, h * 0.18f,
                        w * 0.62f, h * 0.18f,
                        w * 0.50f, h * 0.28f
                    )
                    close()
                }
                onDrawBehind {
                    drawPath(bookPath, color = tint.copy(alpha = 0.14f))
                    drawPath(bookPath, color = tint, style = stroke)
                    drawLine(
                        color = tint,
                        start = Offset(w * 0.50f, h * 0.28f),
                        end = Offset(w * 0.50f, h * 0.83f),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round
                    )
                }
            }
    )
}

@Composable
private fun MoonGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2.1f
) {
    Spacer(
        modifier = modifier
            .size(24.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = strokeWidthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val moonPath = Path().apply {
                    moveTo(w * 0.62f, h * 0.14f)
                    cubicTo(
                        w * 0.33f, h * 0.14f,
                        w * 0.14f, h * 0.34f,
                        w * 0.14f, h * 0.56f
                    )
                    cubicTo(
                        w * 0.14f, h * 0.78f,
                        w * 0.33f, h * 0.90f,
                        w * 0.55f, h * 0.90f
                    )
                    cubicTo(
                        w * 0.72f, h * 0.90f,
                        w * 0.84f, h * 0.80f,
                        w * 0.88f, h * 0.66f
                    )
                    cubicTo(
                        w * 0.72f, h * 0.71f,
                        w * 0.54f, h * 0.65f,
                        w * 0.48f, h * 0.50f
                    )
                    cubicTo(
                        w * 0.43f, h * 0.36f,
                        w * 0.50f, h * 0.22f,
                        w * 0.62f, h * 0.14f
                    )
                    close()
                }
                onDrawBehind {
                    drawPath(moonPath, color = tint.copy(alpha = 0.16f))
                    drawPath(moonPath, color = tint, style = stroke)
                }
            }
    )
}

@Composable
private fun HeartGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2.1f
) {
    Spacer(
        modifier = modifier
            .size(24.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = strokeWidthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val heartPath = Path().apply {
                    moveTo(w * 0.50f, h * 0.84f)
                    cubicTo(
                        w * 0.24f, h * 0.66f,
                        w * 0.12f, h * 0.50f,
                        w * 0.12f, h * 0.34f
                    )
                    cubicTo(
                        w * 0.12f, h * 0.20f,
                        w * 0.23f, h * 0.14f,
                        w * 0.34f, h * 0.14f
                    )
                    cubicTo(
                        w * 0.42f, h * 0.14f,
                        w * 0.47f, h * 0.19f,
                        w * 0.50f, h * 0.25f
                    )
                    cubicTo(
                        w * 0.53f, h * 0.19f,
                        w * 0.58f, h * 0.14f,
                        w * 0.66f, h * 0.14f
                    )
                    cubicTo(
                        w * 0.77f, h * 0.14f,
                        w * 0.88f, h * 0.20f,
                        w * 0.88f, h * 0.34f
                    )
                    cubicTo(
                        w * 0.88f, h * 0.50f,
                        w * 0.76f, h * 0.66f,
                        w * 0.50f, h * 0.84f
                    )
                    close()
                }
                onDrawBehind {
                    drawPath(heartPath, color = tint.copy(alpha = 0.16f))
                    drawPath(heartPath, color = tint, style = stroke)
                }
            }
    )
}

@Composable
private fun BoltGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2.1f
) {
    Spacer(
        modifier = modifier
            .size(24.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = strokeWidthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val boltPath = Path().apply {
                    moveTo(w * 0.56f, h * 0.12f)
                    lineTo(w * 0.22f, h * 0.56f)
                    lineTo(w * 0.49f, h * 0.56f)
                    lineTo(w * 0.44f, h * 0.88f)
                    lineTo(w * 0.78f, h * 0.44f)
                    lineTo(w * 0.51f, h * 0.44f)
                    close()
                }
                onDrawBehind {
                    drawPath(boltPath, color = tint.copy(alpha = 0.18f))
                    drawPath(boltPath, color = tint, style = stroke)
                }
            }
    )
}

/**
 * Sculpted double-layered flame / ember mark for streak counters and hero visuals.
 */
@Composable
fun FlameGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .size(20.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val outerFlame = Path().apply {
                    moveTo(w * 0.52f, h * 0.08f)
                    cubicTo(
                        w * 0.58f, h * 0.26f,
                        w * 0.84f, h * 0.36f,
                        w * 0.84f, h * 0.62f
                    )
                    cubicTo(
                        w * 0.84f, h * 0.80f,
                        w * 0.70f, h * 0.92f,
                        w * 0.50f, h * 0.92f
                    )
                    cubicTo(
                        w * 0.30f, h * 0.92f,
                        w * 0.16f, h * 0.79f,
                        w * 0.16f, h * 0.60f
                    )
                    cubicTo(
                        w * 0.16f, h * 0.46f,
                        w * 0.24f, h * 0.35f,
                        w * 0.30f, h * 0.28f
                    )
                    cubicTo(
                        w * 0.31f, h * 0.38f,
                        w * 0.35f, h * 0.43f,
                        w * 0.40f, h * 0.43f
                    )
                    cubicTo(
                        w * 0.38f, h * 0.28f,
                        w * 0.43f, h * 0.16f,
                        w * 0.52f, h * 0.08f
                    )
                    close()
                }
                val innerFlame = Path().apply {
                    moveTo(w * 0.51f, h * 0.46f)
                    cubicTo(
                        w * 0.56f, h * 0.55f,
                        w * 0.66f, h * 0.62f,
                        w * 0.66f, h * 0.73f
                    )
                    cubicTo(
                        w * 0.66f, h * 0.83f,
                        w * 0.59f, h * 0.90f,
                        w * 0.50f, h * 0.90f
                    )
                    cubicTo(
                        w * 0.41f, h * 0.90f,
                        w * 0.34f, h * 0.83f,
                        w * 0.34f, h * 0.73f
                    )
                    cubicTo(
                        w * 0.34f, h * 0.62f,
                        w * 0.44f, h * 0.55f,
                        w * 0.51f, h * 0.46f
                    )
                    close()
                }
                onDrawBehind {
                    drawPath(outerFlame, color = tint)
                    drawPath(innerFlame, color = Color.White.copy(alpha = 0.38f))
                }
            }
    )
}

@Composable
fun PlusGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2f
) {
    Spacer(
        modifier = modifier
            .size(22.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = strokeWidthDp.dp.toPx()
                val pad = w * 0.20f
                onDrawBehind {
                    drawLine(
                        color = tint,
                        start = Offset(w * 0.5f, pad),
                        end = Offset(w * 0.5f, h - pad),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = tint,
                        start = Offset(pad, h * 0.5f),
                        end = Offset(w - pad, h * 0.5f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
    )
}

@Composable
fun TrophyGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 1.9f
) {
    Spacer(
        modifier = modifier
            .size(22.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = strokeWidthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val cup = Path().apply {
                    moveTo(w * 0.28f, h * 0.18f)
                    lineTo(w * 0.72f, h * 0.18f)
                    lineTo(w * 0.69f, h * 0.46f)
                    cubicTo(
                        w * 0.68f, h * 0.60f,
                        w * 0.60f, h * 0.67f,
                        w * 0.50f, h * 0.67f
                    )
                    cubicTo(
                        w * 0.40f, h * 0.67f,
                        w * 0.32f, h * 0.60f,
                        w * 0.31f, h * 0.46f
                    )
                    close()
                }
                val leftHandle = Path().apply {
                    moveTo(w * 0.28f, h * 0.26f)
                    lineTo(w * 0.16f, h * 0.26f)
                    cubicTo(
                        w * 0.15f, h * 0.42f,
                        w * 0.21f, h * 0.48f,
                        w * 0.31f, h * 0.48f
                    )
                }
                val rightHandle = Path().apply {
                    moveTo(w * 0.72f, h * 0.26f)
                    lineTo(w * 0.84f, h * 0.26f)
                    cubicTo(
                        w * 0.85f, h * 0.42f,
                        w * 0.79f, h * 0.48f,
                        w * 0.69f, h * 0.48f
                    )
                }
                onDrawBehind {
                    drawPath(cup, color = tint.copy(alpha = 0.14f))
                    drawPath(cup, color = tint, style = stroke)
                    drawPath(leftHandle, color = tint, style = stroke)
                    drawPath(rightHandle, color = tint, style = stroke)
                    drawLine(
                        color = tint,
                        start = Offset(w * 0.50f, h * 0.67f),
                        end = Offset(w * 0.50f, h * 0.84f),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = tint,
                        start = Offset(w * 0.32f, h * 0.84f),
                        end = Offset(w * 0.68f, h * 0.84f),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round
                    )
                }
            }
    )
}

@Composable
fun EditGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 1.9f
) {
    Spacer(
        modifier = modifier
            .size(20.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = strokeWidthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val pencil = Path().apply {
                    moveTo(w * 0.67f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.33f)
                    lineTo(w * 0.36f, h * 0.81f)
                    lineTo(w * 0.15f, h * 0.85f)
                    lineTo(w * 0.19f, h * 0.64f)
                    close()
                }
                onDrawBehind {
                    drawPath(pencil, color = tint.copy(alpha = 0.12f))
                    drawPath(pencil, color = tint, style = stroke)
                    drawLine(
                        color = tint,
                        start = Offset(w * 0.58f, h * 0.25f),
                        end = Offset(w * 0.75f, h * 0.42f),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round
                    )
                }
            }
    )
}

@Composable
fun TrashGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 1.9f
) {
    Spacer(
        modifier = modifier
            .size(20.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = strokeWidthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val bin = Path().apply {
                    moveTo(w * 0.24f, h * 0.28f)
                    lineTo(w * 0.28f, h * 0.80f)
                    cubicTo(
                        w * 0.28f, h * 0.85f,
                        w * 0.32f, h * 0.88f,
                        w * 0.37f, h * 0.88f
                    )
                    lineTo(w * 0.63f, h * 0.88f)
                    cubicTo(
                        w * 0.68f, h * 0.88f,
                        w * 0.72f, h * 0.85f,
                        w * 0.72f, h * 0.80f
                    )
                    lineTo(w * 0.76f, h * 0.28f)
                }
                val lid = Path().apply {
                    moveTo(w * 0.39f, h * 0.28f)
                    lineTo(w * 0.39f, h * 0.19f)
                    cubicTo(
                        w * 0.39f, h * 0.15f,
                        w * 0.42f, h * 0.14f,
                        w * 0.46f, h * 0.14f
                    )
                    lineTo(w * 0.54f, h * 0.14f)
                    cubicTo(
                        w * 0.58f, h * 0.14f,
                        w * 0.61f, h * 0.15f,
                        w * 0.61f, h * 0.19f
                    )
                    lineTo(w * 0.61f, h * 0.28f)
                }
                onDrawBehind {
                    drawLine(
                        color = tint,
                        start = Offset(w * 0.16f, h * 0.28f),
                        end = Offset(w * 0.84f, h * 0.28f),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round
                    )
                    drawPath(lid, color = tint, style = stroke)
                    drawPath(bin, color = tint, style = stroke)
                    drawLine(
                        color = tint,
                        start = Offset(w * 0.43f, h * 0.44f),
                        end = Offset(w * 0.44f, h * 0.72f),
                        strokeWidth = stroke.width * 0.9f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = tint,
                        start = Offset(w * 0.57f, h * 0.44f),
                        end = Offset(w * 0.56f, h * 0.72f),
                        strokeWidth = stroke.width * 0.9f,
                        cap = StrokeCap.Round
                    )
                }
            }
    )
}

@Composable
fun CloseGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2f
) {
    Spacer(
        modifier = modifier
            .size(20.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = strokeWidthDp.dp.toPx()
                val pad = w * 0.24f
                onDrawBehind {
                    drawLine(
                        color = tint,
                        start = Offset(pad, pad),
                        end = Offset(w - pad, h - pad),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = tint,
                        start = Offset(w - pad, pad),
                        end = Offset(pad, h - pad),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
    )
}

@Composable
fun UndoGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2f
) {
    Spacer(
        modifier = modifier
            .size(20.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = strokeWidthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val arc = Path().apply {
                    moveTo(w * 0.20f, h * 0.38f)
                    lineTo(w * 0.60f, h * 0.38f)
                    cubicTo(
                        w * 0.76f, h * 0.38f,
                        w * 0.85f, h * 0.48f,
                        w * 0.85f, h * 0.61f
                    )
                    cubicTo(
                        w * 0.85f, h * 0.74f,
                        w * 0.76f, h * 0.82f,
                        w * 0.60f, h * 0.82f
                    )
                    lineTo(w * 0.36f, h * 0.82f)
                }
                val arrow = Path().apply {
                    moveTo(w * 0.35f, h * 0.22f)
                    lineTo(w * 0.18f, h * 0.38f)
                    lineTo(w * 0.35f, h * 0.54f)
                }
                onDrawBehind {
                    drawPath(arc, color = tint, style = stroke)
                    drawPath(arrow, color = tint, style = stroke)
                }
            }
    )
}

@Composable
fun RotateGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 1.9f
) {
    Spacer(
        modifier = modifier
            .size(20.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = strokeWidthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val arcSize = Size(w * 0.64f, h * 0.64f)
                val arcOffset = Offset(w * 0.18f, h * 0.18f)
                val arrow = Path().apply {
                    moveTo(w * 0.68f, h * 0.12f)
                    lineTo(w * 0.80f, h * 0.29f)
                    lineTo(w * 0.61f, h * 0.34f)
                }
                onDrawBehind {
                    drawArc(
                        color = tint,
                        startAngle = -38f,
                        sweepAngle = 290f,
                        useCenter = false,
                        topLeft = arcOffset,
                        size = arcSize,
                        style = stroke
                    )
                    drawPath(arrow, color = tint, style = stroke)
                }
            }
    )
}

/**
 * Smoothly draws a checkmark path from progress 0f..1f with rounded caps and zero GC churn.
 * Overload reading `progress` lazily inside `onDrawBehind` to avoid per-frame recomposition at 120fps.
 */
@Composable
fun AnimatedCheckGlyph(
    progress: () -> Float,
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2.6f
) {
    Spacer(
        modifier = modifier
            .size(22.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val stroke = Stroke(
                    width = strokeWidthDp.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                val fullPath = Path().apply {
                    moveTo(w * 0.20f, h * 0.52f)
                    lineTo(w * 0.41f, h * 0.74f)
                    lineTo(w * 0.80f, h * 0.28f)
                }
                val measure = PathMeasure().apply { setPath(fullPath, false) }
                val totalLength = measure.length
                val segment = Path()

                onDrawBehind {
                    val p = progress().coerceIn(0f, 1f)
                    if (p <= 0.001f) return@onDrawBehind
                    if (p >= 0.999f) {
                        drawPath(fullPath, color = tint, style = stroke)
                    } else {
                        segment.rewind()
                        measure.getSegment(0f, totalLength * p, segment, true)
                        drawPath(segment, color = tint, style = stroke)
                    }
                }
            }
    )
}

@Composable
fun AnimatedCheckGlyph(
    progress: Float,
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2.6f
) {
    AnimatedCheckGlyph(
        progress = { progress },
        tint = tint,
        modifier = modifier,
        strokeWidthDp = strokeWidthDp
    )
}
