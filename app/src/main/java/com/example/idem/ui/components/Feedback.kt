package com.example.idem.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.idem.ui.Ui

data class ConfirmRequest(val message: String, val action: () -> Unit)

/**
 * App-wide notice + confirm host. Keeping this cross-cutting state in one
 * place means screens don't each invent their own alert plumbing.
 */
class FeedbackState {
    var notice by mutableStateOf<String?>(null)
        private set
    var confirm by mutableStateOf<ConfirmRequest?>(null)
        private set

    fun notify(message: String) {
        notice = message
    }

    fun dismissNotice() {
        notice = null
    }

    fun askConfirm(message: String, action: () -> Unit) {
        confirm = ConfirmRequest(message, action)
    }

    fun acceptConfirm() {
        val action = confirm?.action
        confirm = null
        action?.invoke()
    }

    fun dismissConfirm() {
        confirm = null
    }
}

@Composable
fun FeedbackHost(feedback: FeedbackState) {
    val notice = feedback.notice
    if (notice != null) {
        AlertDialog(
            onDismissRequest = { feedback.dismissNotice() },
            containerColor = Ui.Panel,
            titleContentColor = Ui.TextHi,
            textContentColor = Ui.TextMid,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Notice") },
            text = { Text(notice) },
            confirmButton = {
                TextButton(onClick = { feedback.dismissNotice() }) {
                    Text("OK", color = Ui.Primary, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    val confirm = feedback.confirm
    if (confirm != null) {
        AlertDialog(
            onDismissRequest = { feedback.dismissConfirm() },
            containerColor = Ui.Panel,
            titleContentColor = Ui.TextHi,
            textContentColor = Ui.TextMid,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Confirm") },
            text = { Text(confirm.message) },
            confirmButton = {
                TextButton(onClick = { feedback.acceptConfirm() }) {
                    Text("OK", color = Ui.Primary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { feedback.dismissConfirm() }) {
                    Text("Cancel", color = Ui.TextLow)
                }
            },
        )
    }
}
