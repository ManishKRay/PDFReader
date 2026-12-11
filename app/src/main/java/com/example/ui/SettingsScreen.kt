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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
    onSetAutoScrollSpeed: (Float) -> Unit,
    onSetAutoCrop: (Boolean) -> Unit,
    onSetContrastBoost: (Boolean) -> Unit,
    onSetBiometricGlobal: (Boolean) -> Unit,
    onCreateZipBackup: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("PREFERENCES & PRIVACY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
            }
        }

        // Material 3 Light, Dark & Sepia Themes
        item {
            SettingsCard(title = "Reading Theme (Material 3)") {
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

        // Dictionary, Vocabulary & Translation Language Selector
        item {
            SettingsCard(title = "Dictionary, Vocabulary & Translation") {
                Text(
                    "Active language: ${settings.language.displayName} (${settings.language.nativeLabel}) — used for tap-to-meaning dictionary, one-click whole-PDF translation, and Vocabulary.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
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
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Auto-Add Tapped Words to Vocabulary",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "When on, tapped words save automatically. When off, tap Save on the meaning card.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(
                        checked = settings.autoAddVocabOnTap,
                        onCheckedChange = onSetAutoAddVocab,
                        modifier = Modifier.testTag("settings_auto_add_vocab_switch")
                    )
                }
            }
        }

        // Reading, Scroll Mode & Rendering Defaults
        item {
            SettingsCard(title = "PDF Scroll & Reader Display") {
                Text("PDF Scroll Mode", style = MaterialTheme.typography.labelMedium)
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
                Spacer(Modifier.height(4.dp))
                Text("PDF Eye-Comfort Color Filter", style = MaterialTheme.typography.labelMedium)
                Text(
                    "Choose Original paper, Warm Sepia for gentle reading, or pitch-black AMOLED Night for low-light eye comfort.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                    "Sepia & Night Warmth: ${(settings.nightWarmth * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = settings.nightWarmth,
                    onValueChange = onSetNightWarmth,
                    valueRange = 0f..1f
                )
                Text("Kindle Reflow Font Size: ${settings.reflowFontSizeSp} sp", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.reflowFontSizeSp.toFloat(),
                    onValueChange = { onSetReflowFontSize(it.toInt()) },
                    valueRange = 14f..28f
                )
                Text("Hands-Free Auto-Scroll Speed: ${String.format("%.1fx", settings.autoScrollSpeed)}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.autoScrollSpeed,
                    onValueChange = onSetAutoScrollSpeed,
                    valueRange = 0.5f..2.5f
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Auto-Crop White Margins", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = settings.autoCropMargins, onCheckedChange = onSetAutoCrop)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Scanned PDF Contrast Booster", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = settings.contrastBooster, onCheckedChange = onSetContrastBoost)
                }
            }
        }

        // Security, Biometrics & Backup
        item {
            SettingsCard(title = "Security & Backup") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Biometric App Lock", style = MaterialTheme.typography.bodyMedium)
                        Text("Require fingerprint / screen lock on launch", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = settings.biometricGlobalEnabled, onCheckedChange = onSetBiometricGlobal)
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onCreateZipBackup,
                    modifier = Modifier.fillMaxWidth().testTag("settings_backup_zip_button")
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Export Local ZIP / Google Drive Backup")
                }
            }
        }

        // Home Screen Widget & Offline-First Privacy Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Word-of-the-Day Home Screen Widget", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        "Long-press your Android home screen → Widgets → FolioPDF to pin your live Vocabulary Word-of-the-Day card.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text("Offline-First Privacy (Android 7.0 – 15+)", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        "Your PDFs, annotations, OCR text, voice notes, and vocabulary stay stored locally on-device. Cloud AI is invoked only when you tap an AI or Translate action.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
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
        shape = RoundedCornerShape(18.dp),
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
