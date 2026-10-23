package com.app.mindfulwork.ui.parental

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors

@Composable
fun ParentalScaffold(
    kicker: String,
    title: String,
    lede: String,
    backLabel: String? = null,
    onBack: (() -> Unit)? = null,
    nextLabel: String? = null,
    onNext: (() -> Unit)? = null,
    nextEnabled: Boolean = true,
    scroll: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalGeistColors.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(28.dp))
                Text(
                    text = kicker.uppercase(),
                    color = colors.textMuted,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 28.sp,
                    letterSpacing = (-0.6).sp,
                    lineHeight = 34.sp
                )
                if (lede.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = lede,
                        color = colors.textSecondary,
                        fontFamily = GeistSans,
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    )
                }
                Spacer(Modifier.height(20.dp))
                content()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                if (onBack != null && backLabel != null) {
                    Text(
                        text = backLabel,
                        color = colors.textMuted,
                        fontFamily = GeistSans,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                                onClick = onBack
                            )
                            .padding(end = 12.dp, top = 12.dp, bottom = 12.dp)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (onNext != null && nextLabel != null) {
                    Text(
                        text = nextLabel,
                        color = if (nextEnabled) colors.textPrimary else colors.textMuted,
                        fontFamily = GeistSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                enabled = nextEnabled,
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                                onClick = onNext
                            )
                            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CameraDeniedHint(onOpenSettings: () -> Unit) {
    val colors = LocalGeistColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Camera is needed to scan.",
            color = colors.textMuted,
            fontFamily = GeistSans,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Open settings",
            color = colors.textPrimary,
            fontFamily = GeistSans,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            modifier = Modifier
                .clickable(onClick = onOpenSettings)
                .padding(vertical = 12.dp)
        )
    }
}

@Composable
fun NotificationDeniedHint(onOpenSettings: () -> Unit) {
    val colors = LocalGeistColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = "Turn on notifications so this phone can show that parental rules are active.",
            color = colors.textSecondary,
            fontFamily = GeistSans,
            fontSize = 15.sp,
            lineHeight = 21.sp
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Open notification settings",
            color = colors.textPrimary,
            fontFamily = GeistSans,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onOpenSettings)
                .padding(vertical = 12.dp)
        )
    }
}
