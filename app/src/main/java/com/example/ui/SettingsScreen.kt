package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LinkedGoogleAccount
import com.example.data.SupportedLanguage
import com.example.data.UserSettings
import com.example.ui.theme.AppThemeMode
import kotlin.math.abs

@Composable
fun SettingsScreen(
    settings: UserSettings,
    activeGoogleEmail: String = settings.activeGoogleAccountEmail,
    isGoogleConnected: Boolean = false,
    onAddGoogleAccount: () -> Unit = {},
    onSwitchGoogleAccount: (String) -> Unit = {},
    onRemoveGoogleAccount: (String) -> Unit = {},
    onSetTheme: (AppThemeMode) -> Unit,
    onSetLanguage: (SupportedLanguage) -> Unit,
    onSetAutoAddVocab: (Boolean) -> Unit,
    onSetShowTranslateButton: (Boolean) -> Unit = {},
    onSetShowReflowButton: (Boolean) -> Unit = {},
    onSetShowFullScreenButton: (Boolean) -> Unit = {},
    onSetShowVocabButton: (Boolean) -> Unit = {},
    onSetShowReadAloudButton: (Boolean) -> Unit = {},
    onSetShowViewSettingsButton: (Boolean) -> Unit = {},
    onSetShowSearchButton: (Boolean) -> Unit = {},
    onSetShowBookmarksButton: (Boolean) -> Unit = {},
    onSetDefaultZoom: (Float) -> Unit = {},
    onSetMaxZoom: (Float) -> Unit = {},
    onSetShowZoomIndicator: (Boolean) -> Unit = {},
    onSetCleanFullScreenMode: (Boolean) -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Google Accounts (Unlimited Multiple Logins)
        item {
            SettingsCard(title = "Google Accounts (${settings.linkedGoogleAccounts.size})") {
                Text(
                    text = "Connect unlimited Google accounts and switch Drive libraries with one tap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (settings.linkedGoogleAccounts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        settings.linkedGoogleAccounts.forEach { acc ->
                            val isActive = acc.email.equals(activeGoogleEmail, ignoreCase = true)
                            Surface(
                                onClick = { onSwitchGoogleAccount(acc.email) },
                                shape = FolioDialogInputShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_google_account_${acc.email}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    GoogleAccountAvatarBadge(email = acc.email, name = acc.displayName)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = acc.displayName.ifBlank { acc.email.substringBefore("@") },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = acc.email,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isActive) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = if (isGoogleConnected) "Active" else "Selected",
                                            tint = Color(0xFF22C55E),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    IconButton(
                                        onClick = { onRemoveGoogleAccount(acc.email) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Remove ${acc.email}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = onAddGoogleAccount,
                    shape = FolioDialogInputShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_add_google_account_button")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (settings.linkedGoogleAccounts.isEmpty()) "Sign in with Google"
                        else "Add another Google account"
                    )
                }
            }
        }

        // Appearance
        item {
            SettingsCard(title = "Theme") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppThemeMode.entries) { mode ->
                        val selected = settings.themeMode == mode
                        SettingsPillChip(
                            label = mode.label,
                            selected = selected,
                            testTag = "theme_chip_${mode.name.lowercase()}",
                            onClick = { onSetTheme(mode) }
                        )
                    }
                }
            }
        }

        // Zoom & Full Screen Study Mode
        item {
            SettingsCard(title = "Zoom & Full Screen") {
                Text(
                    text = "Default Zoom",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("100%" to 1.0f, "125%" to 1.25f, "150%" to 1.5f, "200%" to 2.0f)) { (lbl, value) ->
                        SettingsPillChip(
                            label = lbl,
                            selected = abs(settings.defaultZoom - value) < 0.05f,
                            testTag = "settings_default_zoom_$lbl",
                            onClick = { onSetDefaultZoom(value) }
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Maximum Pinch Zoom",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("4x" to 4.0f, "6x" to 6.0f, "8x" to 8.0f, "10x" to 10.0f)) { (lbl, value) ->
                        SettingsPillChip(
                            label = lbl,
                            selected = abs(settings.maxZoom - value) < 0.1f,
                            testTag = "settings_max_zoom_$lbl",
                            onClick = { onSetMaxZoom(value) }
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                SettingsSwitchRow(
                    title = "Show zoom badge",
                    subtitle = "Show zoom level pill while zoomed (always hidden in Full Screen)",
                    checked = settings.showZoomIndicator,
                    testTag = "settings_show_zoom_badge_switch",
                    onCheckedChange = onSetShowZoomIndicator
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 2.dp)
                )

                SettingsSwitchRow(
                    title = "Clean Full Screen (Study Mode)",
                    subtitle = "Hide floating buttons in Full Screen. Long-press anywhere on screen to open controls.",
                    checked = settings.cleanFullScreenMode,
                    testTag = "settings_clean_fullscreen_switch",
                    onCheckedChange = onSetCleanFullScreenMode
                )
            }
        }

        // Hide / Show Reader Toolbar Buttons
        item {
            SettingsCard(title = "Reader Toolbar Buttons") {
                Text(
                    text = "Hide buttons you don't need while reading. Hidden options remain available under More (⋮).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SettingsSwitchRow(
                    title = "Translate button",
                    subtitle = "Show Translate icon in the top bar",
                    checked = settings.showTranslateButton,
                    testTag = "settings_show_translate_btn",
                    onCheckedChange = onSetShowTranslateButton
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    title = "Reflow / Liquid Mode button",
                    subtitle = "Show Reflow (Liquid Mode) icon in the top bar",
                    checked = settings.showReflowButton,
                    testTag = "settings_show_reflow_btn",
                    onCheckedChange = onSetShowReflowButton
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    title = "Full Screen button",
                    subtitle = "Show Full Screen icon in the top bar",
                    checked = settings.showFullScreenButton,
                    testTag = "settings_show_fullscreen_btn",
                    onCheckedChange = onSetShowFullScreenButton
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    title = "Vocabulary (ABC) button",
                    subtitle = "Show ABC quick toggle in the top bar",
                    checked = settings.showVocabButton,
                    testTag = "settings_show_vocab_btn",
                    onCheckedChange = onSetShowVocabButton
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    title = "Read Aloud toggle",
                    subtitle = "Show Read Aloud switch in the top bar",
                    checked = settings.showReadAloudButton,
                    testTag = "settings_show_read_aloud_btn",
                    onCheckedChange = onSetShowReadAloudButton
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    title = "Display & Kindle button",
                    subtitle = "Show paper theme & scroll settings icon",
                    checked = settings.showViewSettingsButton,
                    testTag = "settings_show_view_settings_btn",
                    onCheckedChange = onSetShowViewSettingsButton
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    title = "Search button",
                    subtitle = "Show Search icon in the top bar",
                    checked = settings.showSearchButton,
                    testTag = "settings_show_search_btn",
                    onCheckedChange = onSetShowSearchButton
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    title = "Bookmarks button",
                    subtitle = "Show floating Bookmarks edge tab & fullscreen button",
                    checked = settings.showBookmarksButton,
                    testTag = "settings_show_bookmarks_btn",
                    onCheckedChange = onSetShowBookmarksButton
                )
            }
        }

        // Translation & Vocabulary
        item {
            SettingsCard(title = "Language & Vocabulary") {
                Text(
                    text = "Preferred translation & dictionary language",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SupportedLanguage.entries) { lang ->
                        val selected = settings.language == lang
                        SettingsPillChip(
                            label = "${lang.displayName} (${lang.nativeLabel})",
                            selected = selected,
                            testTag = "lang_chip_${lang.code}",
                            onClick = { onSetLanguage(lang) }
                        )
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                SettingsSwitchRow(
                    title = "Auto-save tapped words",
                    subtitle = "Save looked-up words to Vocabulary automatically",
                    checked = settings.autoAddVocabOnTap,
                    testTag = "settings_auto_add_vocab_switch",
                    onCheckedChange = onSetAutoAddVocab
                )
            }
        }

        item {
            CreatorCreditsCard()
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun CreatorCreditsCard() {
    val context = LocalContext.current
    val openExternalUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    Surface(
        shape = FolioDialogShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_creator_credits_card")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "App built by ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "@ManishKRay",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable { openExternalUrl("https://github.com/ManishKRay") }
                        .testTag("creator_handle_link")
                )
                Text(
                    text = " with ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Love",
                    tint = Color(0xFFE11D48),
                    modifier = Modifier.size(16.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                CreatorSocialButton(
                    iconRes = R.drawable.ic_brand_github,
                    label = "GitHub",
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    testTag = "creator_social_github",
                    onClick = { openExternalUrl("https://github.com/ManishKRay") },
                    modifier = Modifier.weight(1f)
                )
                CreatorSocialButton(
                    iconRes = R.drawable.ic_brand_instagram,
                    label = "Instagram",
                    iconTint = Color(0xFFE1306C),
                    testTag = "creator_social_instagram",
                    onClick = { openExternalUrl("https://instagram.com/imanishkray") },
                    modifier = Modifier.weight(1f)
                )
                CreatorSocialButton(
                    iconRes = R.drawable.ic_brand_facebook,
                    label = "Facebook",
                    iconTint = Color(0xFF1877F2),
                    testTag = "creator_social_facebook",
                    onClick = { openExternalUrl("https://facebook.com/imanishkray") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CreatorSocialButton(
    iconRes: Int,
    label: String,
    iconTint: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = FolioDialogInputShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsPillChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        label = {
            Text(
                label,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = FolioDialogShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}
