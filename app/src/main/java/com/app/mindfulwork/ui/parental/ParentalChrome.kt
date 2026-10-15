package com.app.mindfulwork.ui.parental

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
    scroll: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalGeistColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp)
    ) {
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
            letterSpacing = (-0.6).sp
        )
        if (lede.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = lede,
                color = colors.textSecondary,
                fontFamily = GeistSans,
                fontSize = 15.sp,
                lineHeight = 21.sp
            )
        }
        Spacer(Modifier.height(20.dp))
        if (scroll) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                content = content
            )
        } else {
            Column(modifier = Modifier.weight(1f), content = content)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null && backLabel != null) {
                Text(
                    text = backLabel,
                    color = colors.textMuted,
                    fontFamily = GeistSans,
                    fontSize = 16.sp,
                    modifier = Modifier
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                            onClick = onBack
                        )
                        .padding(vertical = 12.dp)
                )
            } else {
                Spacer(Modifier.height(16.dp))
            }
            if (onNext != null && nextLabel != null) {
                Text(
                    text = nextLabel,
                    color = if (nextEnabled) colors.textPrimary else colors.textMuted,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    modifier = Modifier
                        .clickable(
                            enabled = nextEnabled,
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                            onClick = onNext
                        )
                        .padding(vertical = 12.dp)
                )
            }
        }
    }
}
