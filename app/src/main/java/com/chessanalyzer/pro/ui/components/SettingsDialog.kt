package com.chessanalyzer.pro.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessanalyzer.pro.R
import com.chessanalyzer.pro.ui.theme.AppColors
import com.chessanalyzer.pro.util.AppLanguage
import kotlin.math.roundToInt

@Composable
fun SettingsDialog(
    language: AppLanguage,
    targetDepth: Int,
    infiniteAnalysis: Boolean,
    threads: Int,
    showBestArrow: Boolean,
    autoAnalyze: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onDepthChange: (Int) -> Unit,
    onInfiniteChange: (Boolean) -> Unit,
    onThreadsChange: (Int) -> Unit,
    onShowArrowChange: (Boolean) -> Unit,
    onAutoAnalyzeChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Surface,
        title = {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Language selector
                Text(
                    text = stringResource(R.string.language_label),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = language == AppLanguage.ENGLISH,
                        onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                        label = { Text("English") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.AccentCyan.copy(alpha = 0.22f),
                            selectedLabelColor = AppColors.AccentCyan
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = language == AppLanguage.ARABIC,
                        onClick = { onLanguageChange(AppLanguage.ARABIC) },
                        label = { Text("العربية") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.AccentCyan.copy(alpha = 0.22f),
                            selectedLabelColor = AppColors.AccentCyan
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = AppColors.Border)

                // Depth slider
                Column {
                    Text(
                        text = stringResource(R.string.target_depth_label, targetDepth),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (infiniteAnalysis) AppColors.TextMuted else AppColors.TextPrimary
                    )
                    Slider(
                        value = targetDepth.toFloat(),
                        onValueChange = { onDepthChange(it.roundToInt()) },
                        valueRange = 8f..24f,
                        steps = 15,
                        enabled = !infiniteAnalysis,
                        colors = SliderDefaults.colors(
                            thumbColor = AppColors.AccentCyan,
                            activeTrackColor = AppColors.AccentCyan,
                            inactiveTrackColor = AppColors.Border
                        )
                    )
                }

                // Infinite analysis toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.infinite_mode_label),
                            fontSize = 13.sp,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.infinite_mode_desc),
                            fontSize = 11.sp,
                            color = AppColors.TextSecondary
                        )
                    }
                    Switch(
                        checked = infiniteAnalysis,
                        onCheckedChange = onInfiniteChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AppColors.Background,
                            checkedTrackColor = AppColors.AccentCyan
                        )
                    )
                }

                // Threads slider
                Column {
                    Text(
                        text = stringResource(R.string.threads_label, threads),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.TextPrimary
                    )
                    Slider(
                        value = threads.toFloat(),
                        onValueChange = { onThreadsChange(it.roundToInt()) },
                        valueRange = 1f..4f,
                        steps = 2,
                        colors = SliderDefaults.colors(
                            thumbColor = AppColors.AccentCyan,
                            activeTrackColor = AppColors.AccentCyan,
                            inactiveTrackColor = AppColors.Border
                        )
                    )
                }

                // Show best move arrow
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.show_arrow_label),
                        fontSize = 13.sp,
                        color = AppColors.TextPrimary
                    )
                    Switch(
                        checked = showBestArrow,
                        onCheckedChange = onShowArrowChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AppColors.Background,
                            checkedTrackColor = AppColors.AccentCyan
                        )
                    )
                }

                // Auto analyze on move
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.auto_analyze_label),
                        fontSize = 13.sp,
                        color = AppColors.TextPrimary
                    )
                    Switch(
                        checked = autoAnalyze,
                        onCheckedChange = onAutoAnalyzeChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AppColors.Background,
                            checkedTrackColor = AppColors.AccentCyan
                        )
                    )
                }

                HorizontalDivider(color = AppColors.Border)

                Text(
                    text = stringResource(R.string.about_title),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.AccentCyan
                )
                Text(
                    text = stringResource(R.string.about_text),
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = AppColors.TextSecondary
                )
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.close),
                    color = AppColors.AccentCyan,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}
