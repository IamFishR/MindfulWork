package com.app.mindfulwork.ui.parental

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.parental.PinHasher
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors

@Composable
fun ParentalPinScreen(
    title: String,
    lede: String,
    value: String,
    error: String?,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onBack: () -> Unit,
    extraLabel: String? = null,
    onExtra: (() -> Unit)? = null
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
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(28.dp))
                Text(
                    text = "PARENT PIN",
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
                Spacer(Modifier.height(8.dp))
                Text(
                    text = lede,
                    color = colors.textSecondary,
                    fontFamily = GeistSans,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
                Spacer(Modifier.height(28.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(PinHasher.PIN_LENGTH) { index ->
                        val filled = index < value.length
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .border(
                                    1.dp,
                                    if (filled) colors.textPrimary else colors.border,
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (filled) {
                                Text(
                                    text = "•",
                                    color = colors.textPrimary,
                                    fontSize = 22.sp,
                                    fontFamily = GeistSans
                                )
                            }
                        }
                    }
                }
                if (!error.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = error,
                        color = colors.error,
                        fontFamily = GeistSans,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }
            Column(Modifier.fillMaxWidth()) {
                if (extraLabel != null && onExtra != null) {
                    Text(
                        text = extraLabel,
                        color = colors.textMuted,
                        fontFamily = GeistSans,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier
                            .clickable(onClick = onExtra)
                            .padding(vertical = 8.dp)
                    )
                }
                Text(
                    text = "Back",
                    color = colors.textMuted,
                    fontFamily = GeistSans,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    modifier = Modifier
                        .clickable(onClick = onBack)
                        .padding(vertical = 12.dp)
                )
                val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "⌫")
                keys.chunked(3).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .clickable(enabled = key.isNotEmpty()) {
                                        when (key) {
                                            "⌫" -> onBackspace()
                                            else -> onDigit(key[0])
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key,
                                    color = colors.textPrimary,
                                    fontFamily = GeistSans,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = if (key == "⌫") 18.sp else 22.sp
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
