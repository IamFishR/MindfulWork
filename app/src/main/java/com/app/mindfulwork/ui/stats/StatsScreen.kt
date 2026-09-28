package com.app.mindfulwork.ui.stats

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.data.AppUsage
import com.app.mindfulwork.data.UsageSnapshot
import com.app.mindfulwork.ui.motion.LocalReducedMotion
import kotlin.math.roundToInt
import com.app.mindfulwork.ui.components.LauncherDock
import com.app.mindfulwork.ui.components.LauncherTab
import com.app.mindfulwork.ui.components.ScreenHeader
import com.app.mindfulwork.ui.components.UsageChart
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import com.app.mindfulwork.util.formatDuration
import com.app.mindfulwork.util.formatLimit
import com.app.mindfulwork.util.formatPercentDelta

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun StatsScreen(
    usage: UsageSnapshot,
    onBack: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit,
    streakText: String? = null,
    scoreAnimationProgress: Float? = null,
    highlight: AppUsage? = null
) {
    val colors = LocalGeistColors.current
    var showInfo by remember { mutableStateOf(false) }
    val (delta, up) = formatPercentDelta(usage.todayMinutes, usage.yesterdayMinutes)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenHeader(title = "Usage Insights", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            if (!usage.hasPermission) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                        .clickable(onClick = onRequestUsageAccess)
                        .padding(20.dp)
                ) {
                    Text(
                        "Grant usage access",
                        fontFamily = GeistSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "MindfulWork needs usage access to show screen time, distractions, and your focus score.",
                        fontFamily = GeistSans,
                        fontSize = 14.sp,
                        color = colors.textSecondary
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = "SCREEN TIME TODAY",
                    color = colors.textMuted,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = formatDuration(usage.todayMinutes),
                        color = colors.textPrimary,
                        fontFamily = GeistSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 36.sp,
                        letterSpacing = (-1).sp
                    )
                    Spacer(Modifier.size(10.dp))
                    Text(
                        text = delta,
                        color = if (up) colors.textMuted else colors.success,
                        fontFamily = GeistSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    UsageChart(
                        points = usage.hourly.ifEmpty {
                            listOf(
                                com.app.mindfulwork.data.HourlyUsage("9am", 12f),
                                com.app.mindfulwork.data.HourlyUsage("10am", 44f),
                                com.app.mindfulwork.data.HourlyUsage("11am", 16f),
                                com.app.mindfulwork.data.HourlyUsage("12pm", 58f),
                                com.app.mindfulwork.data.HourlyUsage("1pm", 20f),
                                com.app.mindfulwork.data.HourlyUsage("2pm", 36f),
                                com.app.mindfulwork.data.HourlyUsage("3pm", 8f)
                            )
                        }
                    )
                    androidx.compose.foundation.layout.Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // axis labels overlaid at bottom
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val labels = usage.hourly.ifEmpty {
                        listOf("9am", "10am", "11am", "12pm", "1pm", "2pm", "3pm").map {
                            com.app.mindfulwork.data.HourlyUsage(it, 0f)
                        }
                    }
                    labels.forEach { hour ->
                        Text(
                            text = hour.hourLabel,
                            color = colors.textMuted,
                            fontFamily = GeistSans,
                            fontSize = 10.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
            Text(
                text = "TOP DISTRACTIONS",
                color = colors.textMuted,
                fontFamily = GeistSans,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 1.4.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
            val distractions = remember(usage.topApps, highlight) {
                when {
                    highlight == null -> usage.topApps
                    usage.topApps.any { it.packageName == highlight.packageName } -> usage.topApps
                    else -> listOf(highlight) + usage.topApps
                }
            }
            if (distractions.isEmpty()) {
                Text(
                    text = if (usage.hasPermission) "No usage recorded yet today." else "Usage access is required.",
                    color = colors.textSecondary,
                    fontFamily = GeistSans,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
                )
            } else {
                distractions.forEach { app ->
                    val marked = highlight?.packageName == app.packageName
                    val bring = remember(app.packageName) { BringIntoViewRequester() }
                    LaunchedEffect(marked) {
                        if (marked) bring.bringIntoView()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (marked) Modifier.bringIntoViewRequester(bring) else Modifier)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (marked) colors.surface else colors.background.copy(alpha = 0f))
                            .padding(horizontal = 4.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                color = colors.textPrimary,
                                fontFamily = GeistSans,
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Limit: ${formatLimit(app.limitMinutes)}",
                                color = colors.textMuted,
                                fontFamily = GeistSans,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            text = formatDuration(app.minutes),
                            color = colors.textPrimary,
                            fontFamily = GeistSans,
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.invertedBackground)
                    .padding(22.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "FOCUS SCORE",
                            color = colors.invertedMuted,
                            fontFamily = GeistSans,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            letterSpacing = 1.4.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "About focus score",
                            tint = colors.invertedMuted,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable { showInfo = true }
                        )
                    }
                    FocusScoreRing(
                        score = usage.focusScore,
                        hasPermission = usage.hasPermission,
                        progressOverride = scoreAnimationProgress
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = focusCopy(usage.focusScore, usage.hasPermission),
                        color = colors.invertedText,
                        fontFamily = GeistSans,
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    )
                    if (streakText != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = streakText,
                            color = colors.invertedMuted,
                            fontFamily = GeistSans,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.border)
                    )
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Intentionally designed for focus.",
                        color = colors.textMuted,
                        fontFamily = GeistSans,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp, end = 28.dp, bottom = 12.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            LauncherDock(
                selected = LauncherTab.Stats,
                onSelect = { tab ->
                    when (tab) {
                        LauncherTab.Home -> onOpenHome()
                        LauncherTab.Stats -> Unit
                        LauncherTab.Settings -> onOpenSettings()
                    }
                }
            )
        }
    }

    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text("Focus score", fontFamily = GeistSans) },
            text = {
                Text(
                    "Score starts at 100 and drops when you exceed your daily limit or per-app limits. Staying under half of your daily allowance adds a small bonus.",
                    fontFamily = GeistSans
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text("Close", fontFamily = GeistSans) }
            }
        )
    }
}

@Composable
private fun FocusScoreRing(
    score: Int,
    hasPermission: Boolean,
    progressOverride: Float?
) {
    val colors = LocalGeistColors.current
    val reduced = LocalReducedMotion.current
    val anim = remember(score, hasPermission) {
        Animatable(if (reduced || !hasPermission) 1f else 0f)
    }
    LaunchedEffect(score, hasPermission, reduced, progressOverride) {
        if (progressOverride != null) return@LaunchedEffect
        if (!hasPermission || reduced) {
            anim.snapTo(1f)
            return@LaunchedEffect
        }
        anim.snapTo(0f)
        anim.animateTo(1f, tween(durationMillis = 1050, easing = FastOutSlowInEasing))
    }
    val progress = progressOverride?.coerceIn(0f, 1f) ?: anim.value
    val shown = if (hasPermission) {
        (score.coerceAtLeast(0) * progress).roundToInt().toString()
    } else {
        "—"
    }
    val sweep = if (hasPermission) (score.coerceIn(0, 100) / 100f) * progress * 360f else 0f
    Box(
        modifier = Modifier.size(156.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val track = Stroke(width = 2.dp.toPx())
            drawArc(
                color = colors.invertedMuted.copy(alpha = 0.45f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = track
            )
            if (sweep > 0.4f) {
                drawArc(
                    color = colors.invertedText,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = shown,
            color = colors.invertedText,
            fontFamily = GeistSans,
            fontWeight = FontWeight.Normal,
            fontSize = 52.sp,
            letterSpacing = (-1.6).sp
        )
    }
}

private fun focusCopy(score: Int, hasPermission: Boolean): String {
    if (!hasPermission) {
        return "Grant usage access to calculate your focus score from today’s sessions."
    }
    return when {
        score >= 80 -> "Your focus has been exceptional today. You’ve avoided major distraction loops during your work sessions."
        score >= 60 -> "Solid focus today. A few apps pulled more time than planned — worth a glance at your limits."
        else -> "Today drifted toward distraction. Tighten a limit or move noisy apps off Home."
    }
}
