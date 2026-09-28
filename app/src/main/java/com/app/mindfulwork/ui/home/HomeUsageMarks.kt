package com.app.mindfulwork.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.app.mindfulwork.logic.NudgeBar
import com.app.mindfulwork.logic.ScreenTimeRing
import com.app.mindfulwork.logic.edgeStatusDescription
import com.app.mindfulwork.logic.screenTimeDescription
import com.app.mindfulwork.logic.screenTimeLabel
import com.app.mindfulwork.logic.screenTimeLabelShort
import com.app.mindfulwork.ui.motion.LocalReducedMotion
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import com.app.mindfulwork.ui.theme.LocalMonochrome
import kotlin.math.roundToInt

/**
 * 0 at the start of the first appearance, 1 after. Reduced motion and a
 * snapshot override skip the sweep. Later minute ticks do not replay it.
 */
@Composable
internal fun firstReveal(override: Float?): Float {
    val reduced = LocalReducedMotion.current
    val anim = remember { Animatable(if (reduced || override != null) 1f else 0f) }
    LaunchedEffect(reduced, override) {
        if (override != null) return@LaunchedEffect
        if (reduced) {
            anim.snapTo(1f)
        } else if (anim.value < 1f) {
            anim.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
        }
    }
    return if (override != null) override.coerceIn(0f, 1f) else anim.value
}

@Composable
fun HomeScreenTimeRing(
    ring: ScreenTimeRing,
    animationProgress: Float? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clearAndSetSemantics {
                contentDescription = screenTimeDescription(ring)
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScreenTimeRingMark(ring = ring, animationProgress = animationProgress)
        Spacer(Modifier.width(10.dp))
        ScreenTimeCaption(
            full = screenTimeLabel(ring),
            short = screenTimeLabelShort(),
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun ScreenTimeRingMark(
    ring: ScreenTimeRing,
    animationProgress: Float?
) {
    val colors = LocalGeistColors.current
    val mono = LocalMonochrome.current
    val reveal = firstReveal(animationProgress)
    val shownPercent = (ring.percent * reveal).roundToInt().coerceAtLeast(0)
    val sweep = (ring.arcFraction * reveal * 360f).coerceIn(0f, 360f)
    val fill = if (ring.overLimit && !mono) colors.warning else colors.textPrimary
    Box(
        modifier = Modifier.size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val inset = 1.5f
            val diameter = Size(size.width - inset * 2f, size.height - inset * 2f)
            val origin = Offset(inset, inset)
            // Border (#EAEAEA) vanishes at one device pixel, so the track uses
            // the muted text token, still a quiet greyscale rule.
            drawArc(
                color = colors.textMuted.copy(alpha = 0.4f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = origin,
                size = diameter,
                style = Stroke(width = 1f)
            )
            if (sweep > 0.4f) {
                drawArc(
                    color = fill,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = origin,
                    size = diameter,
                    style = Stroke(
                        width = 2f,
                        cap = if (sweep >= 359f) StrokeCap.Butt else StrokeCap.Round
                    )
                )
            }
        }
        Text(
            text = "$shownPercent%",
            style = TextStyle(
                color = colors.textPrimary,
                fontFamily = GeistSans,
                fontWeight = FontWeight.Medium,
                fontSize = when {
                    shownPercent >= 10_000 -> 8.sp
                    shownPercent >= 1_000 -> 9.sp
                    else -> 11.sp
                },
                fontFeatureSettings = "tnum",
                letterSpacing = (-0.2).sp
            )
        )
    }
}

/**
 * Date-line style caption. Prefers "SCREEN TIME · 2h 06m"; drops the used
 * time when the left column is too narrow, then ellipsizes the caption.
 */
@Composable
private fun ScreenTimeCaption(
    full: String,
    short: String,
    modifier: Modifier = Modifier
) {
    Layout(
        modifier = modifier,
        content = {
            ScreenTimeCaptionText(full)
            ScreenTimeCaptionText(short)
        }
    ) { measurables, constraints ->
        val fullPlaceable = measurables[0].measure(
            Constraints(
                maxWidth = Constraints.Infinity,
                maxHeight = constraints.maxHeight
            )
        )
        val shortPlaceable = measurables[1].measure(
            Constraints(
                maxWidth = constraints.maxWidth,
                maxHeight = constraints.maxHeight
            )
        )
        val chosen = if (!constraints.hasBoundedWidth || fullPlaceable.width <= constraints.maxWidth) {
            fullPlaceable
        } else {
            shortPlaceable
        }
        layout(chosen.width, chosen.height) {
            chosen.place(0, 0)
        }
    }
}

@Composable
private fun ScreenTimeCaptionText(text: String) {
    val colors = LocalGeistColors.current
    Text(
        text = text,
        color = colors.textSecondary,
        fontFamily = GeistSans,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        letterSpacing = 1.0.sp,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Nudge and streak turned -90° so they read bottom to top, with the nudge's
 * hairline on the outer edge. [maxLength] is the vertical room; longer copy
 * ellipsizes instead of overlapping the clock or the app list.
 */
@Composable
fun HomeEdgeStatus(
    nudgeText: String?,
    nudgeBar: NudgeBar?,
    streakText: String?,
    maxLength: Dp,
    barAnimationProgress: Float? = null,
    modifier: Modifier = Modifier
) {
    if (nudgeText.isNullOrBlank() && streakText.isNullOrBlank()) return
    val colors = LocalGeistColors.current
    val reveal = firstReveal(barAnimationProgress)
    val description = edgeStatusDescription(nudgeText, nudgeBar, streakText)
    val barModel = if (nudgeText.isNullOrBlank()) null else nudgeBar
    Layout(
        modifier = modifier.clearAndSetSemantics {
            if (description.isNotEmpty()) contentDescription = description
        },
        content = {
            if (!streakText.isNullOrBlank()) {
                SpineLabel(streakText, colors.textMuted, 12.sp)
            }
            if (!nudgeText.isNullOrBlank()) {
                SpineLabel(nudgeText, colors.textSecondary, 13.sp)
            }
            if (barModel != null) {
                NudgeHairline(barModel, reveal)
            }
        }
    ) { measurables, constraints ->
        val cap = maxLength.roundToPx().coerceAtMost(constraints.maxHeight).coerceAtLeast(0)
        var index = 0
        val streak = if (!streakText.isNullOrBlank()) {
            measurables[index++].measure(Constraints(maxWidth = cap))
        } else {
            null
        }
        val nudge = if (!nudgeText.isNullOrBlank()) {
            measurables[index++].measure(Constraints(maxWidth = cap))
        } else {
            null
        }
        val bar = if (barModel != null) {
            val barHeight = (nudge?.width ?: 0).coerceAtLeast(1)
            measurables[index].measure(Constraints.fixed(6, barHeight))
        } else {
            null
        }
        val columnGap = 16.dp.roundToPx()
        val barGap = 8.dp.roundToPx()
        val slack = 1
        val streakWidth = if (streak != null) streak.height + slack * 2 else 0
        val nudgeWidth = if (nudge != null) nudge.height + slack * 2 else 0
        var width = 0
        if (streak != null) width += streakWidth
        if (streak != null && nudge != null) width += columnGap
        if (nudge != null) width += nudgeWidth
        if (bar != null) width += barGap + bar.width
        val height = maxOf(streak?.width ?: 0, nudge?.width ?: 0, bar?.height ?: 0)
        layout(width, height) {
            var x = 0
            if (streak != null) {
                placeBookSpine(streak, x + slack, height)
                x += streakWidth
            }
            if (streak != null && nudge != null) x += columnGap
            if (nudge != null) {
                placeBookSpine(nudge, x + slack, height)
                x += nudgeWidth
            }
            if (bar != null) {
                x += barGap
                bar.placeRelative(x, height - bar.height)
            }
        }
    }
}

@Composable
private fun SpineLabel(text: String, color: Color, size: TextUnit) {
    Text(
        text = text,
        color = color,
        fontFamily = GeistSans,
        fontWeight = FontWeight.Normal,
        fontSize = size,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Track is one device pixel on a pixel center so it stays a true hairline.
 * The fill is two pixels and grows up from the reading start (the bottom).
 */
@Composable
private fun NudgeHairline(bar: NudgeBar, reveal: Float) {
    val colors = LocalGeistColors.current
    val mono = LocalMonochrome.current
    val fill = if (bar.overLimit && !mono) colors.warning else colors.textPrimary
    val track = colors.textMuted.copy(alpha = 0.4f)
    Canvas(Modifier) {
        val shown = (bar.fraction * reveal).coerceIn(0f, 1f)
        val xTrack = size.width - 0.5f
        val xFill = size.width - 1f
        drawLine(
            color = track,
            start = Offset(xTrack, 0f),
            end = Offset(xTrack, size.height),
            strokeWidth = 1f
        )
        val fillPx = size.height * shown
        if (fillPx >= 1f) {
            drawLine(
                color = fill,
                start = Offset(xFill, size.height),
                end = Offset(xFill, size.height - fillPx),
                strokeWidth = 2f,
                cap = StrokeCap.Butt
            )
        }
    }
}

/**
 * -90° (bottom to top). The baseline lands on the outer side, like a spine.
 * [bottom] is the shared baseline of the group so a shorter line still starts
 * level with the longer one.
 */
private fun Placeable.PlacementScope.placeBookSpine(placeable: Placeable, x: Int, bottom: Int) {
    val w = placeable.width
    val h = placeable.height
    val px = x + (h - w) / 2
    val py = bottom - w / 2 - h / 2
    placeable.placeRelativeWithLayer(px, py) {
        rotationZ = -90f
    }
}
