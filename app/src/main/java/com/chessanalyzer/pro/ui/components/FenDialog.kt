package com.chessanalyzer.pro.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessanalyzer.pro.R
import com.chessanalyzer.pro.ui.theme.AppColors

@Composable
fun FenDialog(
    currentFen: String,
    onLoadFen: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var text by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Surface,
        title = {
            Text(
                text = stringResource(R.string.fen_dialog_title),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = {
                            text = it
                            showError = false
                        },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.fen_input_hint),
                                color = AppColors.TextMuted,
                                fontSize = 12.sp
                            )
                        },
                        isError = showError,
                        singleLine = false,
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AppColors.AccentCyan,
                            unfocusedBorderColor = AppColors.Border,
                            focusedTextColor = AppColors.TextPrimary,
                            unfocusedTextColor = AppColors.TextPrimary,
                            cursorColor = AppColors.AccentCyan
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (showError) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.fen_invalid),
                        color = AppColors.AccentDanger,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(currentFen))
                        copied = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(if (copied) R.string.fen_copied else R.string.fen_copy),
                        color = if (copied) AppColors.AccentEmerald else AppColors.AccentCyan,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = onLoadFen(text.trim())
                    if (ok) onDismiss() else showError = true
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.AccentCyan,
                    contentColor = AppColors.Background
                )
            ) {
                Text(stringResource(R.string.fen_load))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = AppColors.TextSecondary)
            }
        }
    )
}
