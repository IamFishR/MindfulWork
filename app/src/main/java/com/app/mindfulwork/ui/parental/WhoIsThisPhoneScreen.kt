package com.app.mindfulwork.ui.parental

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.parental.ParentalMode
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors

@Composable
fun WhoIsThisPhoneScreen(
    selected: ParentalMode,
    hint: String,
    onSelect: (ParentalMode) -> Unit,
    onContinue: () -> Unit,
    onClose: (() -> Unit)?
) {
    val colors = LocalGeistColors.current
    ParentalScaffold(
        kicker = "This phone",
        title = "Who is this phone for?",
        lede = "Personal stays the MindfulWork you already have.",
        backLabel = if (onClose != null) "Close" else null,
        onBack = onClose,
        nextLabel = "Continue",
        onNext = onContinue
    ) {
        ModeChoice(
            title = "Personal",
            chip = "Default",
            subtitle = "Calm Home for you. No lock.",
            selected = selected == ParentalMode.Personal,
            onClick = { onSelect(ParentalMode.Personal) }
        )
        ModeChoice(
            title = "Parent",
            subtitle = "Set rules, pair by QR, give unlock codes.",
            selected = selected == ParentalMode.Parent,
            onClick = { onSelect(ParentalMode.Parent) }
        )
        ModeChoice(
            title = "Child",
            subtitle = "Follows the rules. Can lock this phone.",
            selected = selected == ParentalMode.Child,
            onClick = { onSelect(ParentalMode.Child) }
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = hint,
            color = colors.textMuted,
            fontFamily = GeistSans,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun ModeChoice(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    chip: String? = null
) {
    val colors = LocalGeistColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 3.dp)
                .size(18.dp)
                .clip(CircleShape)
                .border(1.5.dp, if (selected) colors.textPrimary else colors.textMuted, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colors.textPrimary)
                )
            }
        }
        Column(Modifier.padding(start = 14.dp).weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontFamily = GeistSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (chip != null) {
                    Text(
                        text = "  $chip",
                        color = colors.textMuted,
                        fontFamily = GeistSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        letterSpacing = 0.4.sp,
                        lineHeight = 16.sp
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = colors.textMuted,
                fontFamily = GeistSans,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}
