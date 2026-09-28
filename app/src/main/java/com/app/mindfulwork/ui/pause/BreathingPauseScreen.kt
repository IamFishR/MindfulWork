package com.app.mindfulwork.ui.pause

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.logic.breathingPose
import com.app.mindfulwork.logic.limitPauseMessage
import com.app.mindfulwork.ui.motion.LocalReducedMotion
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors
import kotlinx.coroutines.isActive

private const val CHOICE_AFTER_MS = 8_000L
private const val REDUCED_LABEL = "Breathe in… breathe out"

@Composable
fun BreathingPauseScreen(
    appLabel: String,
    usedMinutes: Int,
    limitMinutes: Int,
    onOpenAnyway: () -> Unit,
    onClose: () -> Unit,
    previewElapsedMillis: Long? = null,
    forceChoice: Boolean = false
) {
    val colors = LocalGeistColors.current
    val reducedMotion = LocalReducedMotion.current
    var elapsed by remember(previewElapsedMillis) {
        mutableLongStateOf(previewElapsedMillis ?: 0L)
    }
    LaunchedEffect(previewElapsedMillis, forceChoice, reducedMotion) {
        if (previewElapsedMillis != null || forceChoice || reducedMotion) return@LaunchedEffect
        val start = withFrameMillis { it }
        while (isActive) {
            val now = withFrameMillis { it }
            elapsed = now - start
            if (elapsed >= CHOICE_AFTER_MS) break
        }
    }
    val showChoice = forceChoice || (previewElapsedMillis == null && (reducedMotion || elapsed >= CHOICE_AFTER_MS))
    val pose = breathingPose(previewElapsedMillis ?: elapsed)
    val scale = when {
        reducedMotion -> 0.82f
        showChoice -> 0.82f
        else -> pose.scale
    }
    val phaseLabel = if (reducedMotion || (showChoice && reducedMotion)) REDUCED_LABEL else pose.label

    BackHandler(onBack = onClose)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(168.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(CircleShape)
                    .border(1.5.dp, colors.textPrimary, CircleShape)
                    .background(colors.textPrimary.copy(alpha = 0.06f))
            )
        }
        Spacer(Modifier.height(28.dp))
        if (!showChoice || reducedMotion) {
            Text(
                text = if (reducedMotion) REDUCED_LABEL else phaseLabel,
                color = colors.textPrimary,
                fontFamily = GeistSans,
                fontWeight = FontWeight.Medium,
                fontSize = 22.sp,
                textAlign = TextAlign.Center
            )
        }
        if (showChoice) {
            if (!reducedMotion) {
                Text(
                    text = appLabel,
                    color = colors.textPrimary,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                Spacer(Modifier.height(28.dp))
                Text(
                    text = appLabel,
                    color = colors.textPrimary,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = limitPauseMessage(appLabel, usedMinutes, limitMinutes),
                color = colors.textSecondary,
                fontFamily = GeistSans,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(36.dp))
            ChoiceButton(label = "Open anyway", emphasized = true, onClick = onOpenAnyway)
            Spacer(Modifier.height(8.dp))
            ChoiceButton(label = "Close", emphasized = false, onClick = onClose)
        }
    }
}

@Composable
private fun ChoiceButton(
    label: String,
    emphasized: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalGeistColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(if (emphasized) colors.textPrimary else colors.background)
            .border(1.dp, if (emphasized) colors.textPrimary else colors.border, CircleShape)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (emphasized) colors.background else colors.textPrimary,
            fontFamily = GeistSans,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp
        )
    }
}
