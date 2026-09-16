package com.app.mindfulwork.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors

@Composable
fun SetHomePrompt(
    onSetAsHome: () -> Unit,
    onLater: () -> Unit
) {
    val colors = LocalGeistColors.current
    AlertDialog(
        onDismissRequest = onLater,
        containerColor = colors.background,
        title = {
            Text(
                text = "Set as Home screen",
                fontFamily = GeistSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                color = colors.textPrimary
            )
        },
        text = {
            Column {
                Text(
                    text = "MindfulWork is a full-screen launcher. Set it as your default Home app so the Home button opens this screen instead of a regular app.",
                    fontFamily = GeistSans,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "If you skip, we’ll ask again in a few days.",
                    fontFamily = GeistSans,
                    fontSize = 13.sp,
                    color = colors.textMuted
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSetAsHome) {
                Text(
                    "Set as Home",
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onLater) {
                Text("Not now", fontFamily = GeistSans, color = colors.textSecondary)
            }
        }
    )
}
