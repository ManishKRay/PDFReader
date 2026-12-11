package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PdfColorFilterMode
import com.example.data.PdfScrollMode
import com.example.data.SupportedLanguage
import com.example.data.UserSettings
import com.example.ui.theme.AppThemeMode

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onSetTheme: (AppThemeMode) -> Unit,
    onSetLanguage: (SupportedLanguage) -> Unit,
    onSetAutoAddVocab: (Boolean) -> Unit,
    onSetPdfScrollMode: (PdfScrollMode) -> Unit,
    onSetPdfColorFilter: (PdfColorFilterMode) -> Unit,
    onSetNightWarmth: (Float) -> Unit,
    onSetReflowFontSize: (Int) -> Unit,
    onSetAutoScrollSpeed: (Float) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }

        // Theme
        item {
            SettingsCard(title = "Theme") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppThemeMode.entries) { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetTheme(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Language & Dictionary
        item {
            SettingsCard(title = "Language") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SupportedLanguage.entries) { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onSetLanguage(lang) },
                            label = { Text("${lang.displayName} (${lang.nativeLabel})") },
                            modifier = Modifier.testTag("lang_chip_${lang.code}")
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Auto-add tapped words",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.autoAddVocabOnTap,
                        onCheckedChange = onSetAutoAddVocab,
                        modifier = Modifier.testTag("settings_auto_add_vocab_switch")
                    )
                }
            }
        }

        // Reader Display
        item {
            SettingsCard(title = "Reader") {
                Text("Scroll mode", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PdfScrollMode.entries) { mode ->
                        FilterChip(
                            selected = settings.pdfScrollMode == mode,
                            onClick = { onSetPdfScrollMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("scroll_mode_chip_${mode.name.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text("Color filter", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PdfColorFilterMode.entries) { mode ->
                        FilterChip(
                            selected = settings.pdfColorFilter == mode,
                            onClick = { onSetPdfColorFilter(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("settings_color_filter_${mode.name.lowercase()}")
                        )
                    }
                }
                Text(
                    "Warmth: ${(settings.nightWarmth * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = settings.nightWarmth,
                    onValueChange = onSetNightWarmth,
                    valueRange = 0f..1f
                )
                Text("Reflow font size: ${settings.reflowFontSizeSp} sp", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.reflowFontSizeSp.toFloat(),
                    onValueChange = { onSetReflowFontSize(it.toInt()) },
                    valueRange = 14f..28f
                )
                Text("Auto-scroll speed: ${String.format("%.1fx", settings.autoScrollSpeed)}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.autoScrollSpeed,
                    onValueChange = onSetAutoScrollSpeed,
                    valueRange = 0.5f..2.5f
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}
