package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BubbleSize
import com.example.data.model.BubbleTapAction
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import com.example.overlay.FloatingBubbleView
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HeroNavyStart
import com.example.ui.viewmodel.PermissionStatus
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    permissionStatus: PermissionStatus,
    onBubbleOpacityChange: (Float) -> Unit,
    onBubbleSizeChange: (BubbleSize) -> Unit,
    onBubbleSnapChange: (Boolean) -> Unit,
    onBubbleTapActionChange: (BubbleTapAction) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestScreenCapture: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .fillMaxSize()
        ) {
            item {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Customize your floating bubble, theme, and privacy controls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                SectionCard(title = "Floating Bubble Appearance") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(HeroNavyStart, CobaltPrimary.copy(alpha = 0.7f), CyanAccent.copy(alpha = 0.55f))
                                )
                            )
                    ) {
                        FloatingBubbleView(
                            bubbleSize = preferences.bubbleSize,
                            opacity = preferences.bubbleOpacity,
                            sourceCode = preferences.sourceLanguageCode,
                            targetCode = preferences.targetLanguageCode,
                            isBusy = false,
                            onTap = {},
                            onDragDelta = { _, _ -> },
                            onDragEnd = {}
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Bubble Transparency", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${(preferences.bubbleOpacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = preferences.bubbleOpacity,
                        onValueChange = onBubbleOpacityChange,
                        valueRange = 0.4f..1.0f
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Bubble Size", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        BubbleSize.entries.forEachIndexed { index, size ->
                            SegmentedButton(
                                selected = preferences.bubbleSize == size,
                                onClick = { onBubbleSizeChange(size) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = BubbleSize.entries.size
                                )
                            ) {
                                Text(size.label)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    SettingsSwitchRow(
                        title = "Auto-snap to screen edge",
                        subtitle = "Keep the bubble tucked neatly along the side after dragging",
                        checked = preferences.bubbleSnapToEdge,
                        onCheckedChange = onBubbleSnapChange
                    )
                }
            }

            item {
                SectionCard(title = "Default Bubble Tap Action") {
                    BubbleTapAction.entries.forEach { action ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onBubbleTapActionChange(action) }
                                .padding(vertical = 6.dp)
                        ) {
                            RadioButton(
                                selected = preferences.bubbleTapAction == action,
                                onClick = { onBubbleTapActionChange(action) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = action.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = action.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Appearance") {
                    Text("Theme Mode", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = preferences.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = ThemeMode.entries.size
                                )
                            ) {
                                Text(mode.label)
                            }
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Translation Preferences") {
                    SettingsSwitchRow(
                        title = "Save translation history",
                        subtitle = "Store translations locally on your device for search and favorites",
                        checked = preferences.autoSaveHistory,
                        onCheckedChange = onAutoSaveChange
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    SettingsSwitchRow(
                        title = "Auto-speak translations",
                        subtitle = "Read translated text aloud automatically after detection",
                        checked = preferences.autoSpeakTranslation,
                        onCheckedChange = onAutoSpeakChange
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    SettingsSwitchRow(
                        title = "Wi-Fi only for offline packs",
                        subtitle = "Download ML Kit offline language models only on Wi-Fi",
                        checked = preferences.wifiOnlyModelDownload,
                        onCheckedChange = onWifiOnlyChange
                    )
                }
            }

            item {
                SectionCard(title = "Permissions & Privacy") {
                    PermissionSettingRow(
                        icon = Icons.Rounded.Layers,
                        title = "Display Over Other Apps",
                        subtitle = if (permissionStatus.overlayGranted) "Granted" else "Required for floating bubble",
                        granted = permissionStatus.overlayGranted,
                        actionLabel = if (permissionStatus.overlayGranted) "Manage" else "Grant",
                        onClick = onRequestOverlayPermission
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    PermissionSettingRow(
                        icon = Icons.Rounded.ScreenshotMonitor,
                        title = "Screen Capture Session",
                        subtitle = if (permissionStatus.projectionActive) "Active for this session" else "Requested on demand when capturing",
                        granted = permissionStatus.projectionActive,
                        actionLabel = if (permissionStatus.projectionActive) "Active" else "Enable",
                        onClick = onRequestScreenCapture
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    PermissionSettingRow(
                        icon = Icons.Rounded.AccessibilityNew,
                        title = "Accessibility Screen Helper (Optional)",
                        subtitle = if (permissionStatus.accessibilityEnabled) "Connected" else "Reads UI text nodes without screenshots",
                        granted = permissionStatus.accessibilityEnabled,
                        actionLabel = if (permissionStatus.accessibilityEnabled) "Enabled" else "Open",
                        onClick = onOpenAccessibilitySettings
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldSuccess.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Privacy Promise: TapTranslate never captures your screen in the background. Capture runs only when you tap the bubble, processes in memory, and discards image frames immediately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (granted) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        TextButton(onClick = onClick) {
            Text(actionLabel)
        }
    }
}
