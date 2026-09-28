package com.app.mindfulwork.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.data.InstalledApp
import com.app.mindfulwork.data.ThemeMode
import com.app.mindfulwork.ui.components.GeistToggle
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors

private const val HOME_CAP = 5

@Composable
fun QuickSetupHint(
    onTry: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalGeistColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "New: quick setup",
            color = colors.textSecondary,
            fontFamily = GeistSans,
            fontSize = 13.sp
        )
        Text(
            text = "  ·  ",
            color = colors.textMuted,
            fontFamily = GeistSans,
            fontSize = 13.sp
        )
        Text(
            text = "Try it",
            color = colors.textPrimary,
            fontFamily = GeistSans,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            modifier = Modifier.clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onTry
            )
        )
        Text(
            text = "  /  ",
            color = colors.textMuted,
            fontFamily = GeistSans,
            fontSize = 13.sp
        )
        Text(
            text = "Dismiss",
            color = colors.textMuted,
            fontFamily = GeistSans,
            fontSize = 13.sp,
            modifier = Modifier.clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss
            )
        )
    }
}

@Composable
fun OnboardingScreen(
    apps: List<InstalledApp>,
    selectedHomeIds: List<String>,
    themeMode: ThemeMode,
    monochrome: Boolean,
    onHomeSelection: (List<String>) -> Unit,
    onSetLimit: (String, Int) -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onMonochrome: (Boolean) -> Unit,
    onFinished: () -> Unit,
    initialStep: Int = 0,
    initialLimitPackage: String? = null
) {
    val colors = LocalGeistColors.current
    var step by remember { mutableIntStateOf(initialStep.coerceIn(0, 2)) }
    var picked by remember { mutableStateOf(selectedHomeIds.distinct().take(HOME_CAP)) }
    var picksTouched by remember { mutableStateOf(false) }
    var limitPackage by remember { mutableStateOf(initialLimitPackage) }
    var limitMinutes by remember { mutableIntStateOf(30) }
    LaunchedEffect(selectedHomeIds) {
        if (!picksTouched) {
            picked = selectedHomeIds.distinct().take(HOME_CAP)
        }
    }

    BackHandler {
        if (step > 0) step -= 1
    }

    fun skip() {
        if (step >= 2) onFinished() else step += 1
    }

    fun next() {
        when (step) {
            0 -> {
                onHomeSelection(picked.toList())
                step = 1
            }
            1 -> {
                val pkg = limitPackage
                if (pkg != null) onSetLimit(pkg, limitMinutes)
                step = 2
            }
            else -> onFinished()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp)
    ) {
        Spacer(Modifier.height(28.dp))
        Text(
            text = "QUICK SETUP",
            color = colors.textMuted,
            fontFamily = GeistSans,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            letterSpacing = 1.4.sp
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = when (step) {
                0 -> "Choose Home apps"
                1 -> "Set one limit"
                else -> "Choose a theme"
            },
            color = colors.textPrimary,
            fontFamily = GeistSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 28.sp,
            letterSpacing = (-0.6).sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when (step) {
                0 -> "Pick up to 5. You can change these later."
                1 -> "Optional. A gentle pause when you pass it."
                else -> "System follows the phone. Monochrome is a separate switch."
            },
            color = colors.textSecondary,
            fontFamily = GeistSans,
            fontSize = 15.sp,
            lineHeight = 21.sp
        )
        Spacer(Modifier.height(20.dp))
        ProgressDots(step = step)
        Spacer(Modifier.height(16.dp))

        when (step) {
            0 -> HomePickStep(
                apps = apps,
                picked = picked,
                onToggle = { id ->
                    picksTouched = true
                picked = when {
                    id in picked -> picked.filterNot { it == id }
                    picked.size < HOME_CAP -> picked + id
                    else -> picked
                }
                },
                modifier = Modifier.weight(1f)
            )
            1 -> LimitStep(
                apps = apps,
                selected = limitPackage,
                minutes = limitMinutes,
                onSelect = { limitPackage = it },
                onMinutes = { limitMinutes = it },
                modifier = Modifier.weight(1f)
            )
            else -> ThemeStep(
                themeMode = themeMode,
                monochrome = monochrome,
                onThemeMode = onThemeMode,
                onMonochrome = onMonochrome,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Skip",
                color = colors.textMuted,
                fontFamily = GeistSans,
                fontSize = 16.sp,
                modifier = Modifier
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = ::skip
                    )
                    .padding(vertical = 12.dp)
            )
            Text(
                text = if (step == 2) "Done" else "Continue",
                color = colors.textPrimary,
                fontFamily = GeistSans,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                modifier = Modifier
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = ::next
                    )
                    .padding(vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun ProgressDots(step: Int) {
    val colors = LocalGeistColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { index ->
            Box(
                modifier = Modifier
                    .size(if (index == step) 8.dp else 6.dp)
                    .clip(CircleShape)
                    .background(if (index == step) colors.textPrimary else colors.border)
            )
        }
    }
}

@Composable
private fun HomePickStep(
    apps: List<InstalledApp>,
    picked: List<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalGeistColors.current
    Column(modifier) {
        Text(
            text = "${picked.size} of $HOME_CAP",
            color = colors.textMuted,
            fontFamily = GeistSans,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(apps, key = { it.id }) { app ->
                val on = app.id in picked
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggle(app.id) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = app.label,
                        color = colors.textPrimary,
                        fontFamily = GeistSans,
                        fontWeight = if (on) FontWeight.Medium else FontWeight.Normal,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (on) {
                        Text(
                            text = "Added",
                            color = colors.textSecondary,
                            fontFamily = GeistSans,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LimitStep(
    apps: List<InstalledApp>,
    selected: String?,
    minutes: Int,
    onSelect: (String) -> Unit,
    onMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalGeistColors.current
    Column(modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "–",
                color = colors.textPrimary,
                fontFamily = GeistSans,
                fontSize = 22.sp,
                modifier = Modifier
                    .clickable { onMinutes((minutes - 5).coerceAtLeast(5)) }
                    .padding(12.dp)
            )
            Text(
                text = "$minutes min",
                color = colors.textPrimary,
                fontFamily = GeistSans,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                text = "+",
                color = colors.textPrimary,
                fontFamily = GeistSans,
                fontSize = 22.sp,
                modifier = Modifier
                    .clickable { onMinutes((minutes + 5).coerceAtMost(24 * 60)) }
                    .padding(12.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(apps, key = { it.id }) { app ->
                val on = app.packageName == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(app.packageName) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .border(1.dp, if (on) colors.textPrimary else colors.textMuted, CircleShape)
                            .background(if (on) colors.textPrimary else colors.background)
                    )
                    Spacer(Modifier.size(12.dp))
                    Text(
                        text = app.label,
                        color = colors.textPrimary,
                        fontFamily = GeistSans,
                        fontWeight = if (on) FontWeight.Medium else FontWeight.Normal,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeStep(
    themeMode: ThemeMode,
    monochrome: Boolean,
    onThemeMode: (ThemeMode) -> Unit,
    onMonochrome: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalGeistColors.current
    Column(modifier) {
        ThemeMode.entries.forEach { mode ->
            val on = mode == themeMode
            Text(
                text = mode.name,
                color = colors.textPrimary,
                fontFamily = GeistSans,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 18.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onThemeMode(mode) }
                    .padding(vertical = 14.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Monochrome",
                    color = colors.textPrimary,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp
                )
                Text(
                    text = "Remove colour from the UI",
                    color = colors.textMuted,
                    fontFamily = GeistSans,
                    fontSize = 13.sp
                )
            }
            GeistToggle(checked = monochrome, onCheckedChange = onMonochrome)
        }
    }
}
