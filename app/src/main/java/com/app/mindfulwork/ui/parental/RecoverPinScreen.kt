package com.app.mindfulwork.ui.parental

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mindfulwork.ui.components.SearchField
import com.app.mindfulwork.ui.theme.GeistSans
import com.app.mindfulwork.ui.theme.LocalGeistColors

@Composable
fun RecoverPinScreen(
    error: String?,
    onSubmit: (String) -> Unit,
    onBack: () -> Unit,
    followUp: String = "Then choose a new six-digit PIN."
) {
    val colors = LocalGeistColors.current
    var code by rememberSaveable { mutableStateOf("") }
    ParentalScaffold(
        kicker = "Recovery",
        title = "Forgotten PIN",
        lede = "Type the code you wrote down at setup.",
        backLabel = "Back",
        onBack = onBack,
        nextLabel = "Continue",
        onNext = { onSubmit(code) },
        nextEnabled = code.isNotBlank()
    ) {
        SearchField(value = code, onValueChange = { code = it.uppercase() }, placeholder = "MW-····-····-····")
        Spacer(Modifier.height(12.dp))
        if (!error.isNullOrBlank()) {
            Text(error, color = colors.error, fontFamily = GeistSans, fontSize = 13.sp, lineHeight = 18.sp)
        } else {
            Text(
                text = followUp,
                color = colors.textSecondary,
                fontFamily = GeistSans,
                fontSize = 15.sp,
                lineHeight = 22.sp
            )
        }
    }
}
