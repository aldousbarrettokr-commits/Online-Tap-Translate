package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TranslationHistoryEntity
import com.example.data.model.SupportedLanguage
import com.example.data.model.TranslationOutput
import com.example.data.model.TranslationSourceMode
import com.example.data.model.UserPreferences
import com.example.ui.components.LanguagePairSelectorCard
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.TranslationItemCard
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HeroNavyStart
import com.example.ui.viewmodel.ImageTranslationState
import com.example.ui.viewmodel.PermissionStatus

@Composable
fun HomeScreen(
    preferences: UserPreferences,
    permissionStatus: PermissionStatus,
    isBubbleRunning: Boolean,
    recentTranslations: List<TranslationHistoryEntity>,
    quickOutput: TranslationOutput?,
    isQuickTranslating: Boolean,
    quickError: String?,
    isListening: Boolean,
    liveRecognizedSpeech: String,
    speechError: String?,
    imageState: ImageTranslationState,
    onToggleBubble: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestScreenCapture: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onSelectSourceLanguage: (String) -> Unit,
    onSelectTargetLanguage: (String) -> Unit,
    onSwapLanguages: () -> Unit,
    onTranslateQuickText: (String) -> Unit,
    onClearQuickResult: () -> Unit,
    onToggleQuickFavorite: () -> Unit,
    onSpeak: (String, String) -> Unit,
    onStartVoiceClick: () -> Unit,
    onStopVoiceClick: () -> Unit,
    onPickImageClick: () -> Unit,
    onClearImageResult: () -> Unit,
    onToggleHistoryFavorite: (TranslationHistoryEntity) -> Unit,
    onSeeAllHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var pickingSource by remember { mutableStateOf(false) }
    var pickingTarget by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var quickInput by remember { mutableStateOf("") }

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
                HeroBubbleControlCard(
                    isBubbleRunning = isBubbleRunning,
                    permissionStatus = permissionStatus,
                    onToggleBubble = onToggleBubble,
                    onOpenSettings = onOpenSettings
                )
            }

            item {
                PermissionReadinessStrip(
                    status = permissionStatus,
                    onOverlayClick = onRequestOverlayPermission,
                    onScreenCaptureClick = onRequestScreenCapture,
                    onAccessibilityClick = onOpenAccessibilitySettings,
                    onInfoClick = { showPermissionDialog = true }
                )
            }

            item {
                LanguagePairSelectorCard(
                    sourceCode = preferences.sourceLanguageCode,
                    targetCode = preferences.targetLanguageCode,
                    onSelectSourceClick = { pickingSource = true },
                    onSelectTargetClick = { pickingTarget = true },
                    onSwapClick = onSwapLanguages
                )
            }

            item {
                QuickModesRow(
                    onVoiceClick = {
                        showVoiceSheet = true
                        onStartVoiceClick()
                    },
                    onImageClick = onPickImageClick,
                    onScreenGuideClick = {
                        if (!isBubbleRunning) {
                            onToggleBubble()
                        } else {
                            showPermissionDialog = true
                        }
                    }
                )
            }

            item {
                QuickInlineTranslatorCard(
                    input = quickInput,
                    onInputChange = { quickInput = it },
                    isTranslating = isQuickTranslating,
                    output = quickOutput,
                    error = quickError,
                    onTranslate = { onTranslateQuickText(quickInput) },
                    onClear = {
                        quickInput = ""
                        onClearQuickResult()
                    },
                    onSpeak = onSpeak,
                    onToggleFavorite = onToggleQuickFavorite
                )
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Recent Translations",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (recentTranslations.isNotEmpty()) {
                        TextButton(onClick = onSeeAllHistory) {
                            Text("See All")
                        }
                    }
                }
            }

            if (recentTranslations.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CobaltPrimary.copy(alpha = 0.12f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = CobaltPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "No translations yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Start the floating bubble or type above to translate instantly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(recentTranslations, key = { it.id }) { item ->
                    val modeLabel = runCatching {
                        TranslationSourceMode.valueOf(item.sourceMode).label
                    }.getOrDefault("Translated")
                    TranslationItemCard(
                        originalText = item.sourceText,
                        translatedText = item.translatedText,
                        detectedSourceCode = item.detectedLanguageCode,
                        targetLanguageCode = item.targetLanguageCode,
                        modeLabel = modeLabel,
                        isFavorite = item.isFavorite,
                        onSpeak = { onSpeak(item.translatedText, item.targetLanguageCode) },
                        onToggleFavorite = { onToggleHistoryFavorite(item) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (pickingSource) {
        LanguagePickerSheet(
            title = "Translate From",
            includeAuto = true,
            selectedCode = preferences.sourceLanguageCode,
            onSelect = { onSelectSourceLanguage(it.code) },
            onDismiss = { pickingSource = false }
        )
    }

    if (pickingTarget) {
        LanguagePickerSheet(
            title = "Translate To",
            includeAuto = false,
            selectedCode = preferences.targetLanguageCode,
            onSelect = { onSelectTargetLanguage(it.code) },
            onDismiss = { pickingTarget = false }
        )
    }

    if (showVoiceSheet) {
        VoiceTranslationSheet(
            isListening = isListening,
            recognizedSpeech = liveRecognizedSpeech,
            speechError = speechError,
            output = quickOutput,
            isTranslating = isQuickTranslating,
            onStartListening = onStartVoiceClick,
            onStopListening = onStopVoiceClick,
            onSpeak = onSpeak,
            onDismiss = {
                onStopVoiceClick()
                showVoiceSheet = false
            }
        )
    }

    if (imageState.imageUri != null) {
        ImageTranslationSheet(
            state = imageState,
            targetLanguageCode = preferences.targetLanguageCode,
            onSpeak = onSpeak,
            onDismiss = onClearImageResult
        )
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text("How TapTranslate Works") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "1. Display Over Other Apps lets the floating bubble stay accessible in Facebook, TikTok, Messenger, Chrome, or games.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "2. Screen Capture (MediaProjection) only runs for a single frame when you tap the bubble to read text. Screenshots are processed in memory and never stored.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "3. Optional Accessibility Helper allows instant text detection on standard UI controls without taking a screen frame.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPermissionDialog = false }) {
                    Text("Got It")
                }
            }
        )
    }
}

@Composable
private fun HeroBubbleControlCard(
    isBubbleRunning: Boolean,
    permissionStatus: PermissionStatus,
    onToggleBubble: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_translate),
                contentDescription = "TapTranslate atmospheric hero background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                HeroNavyStart.copy(alpha = 0.88f),
                                HeroNavyStart.copy(alpha = 0.72f),
                                CobaltPrimary.copy(alpha = 0.62f)
                            )
                        )
                    )
            )
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "TapTranslate",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBubbleRunning) {
                                    "Floating bubble active over apps"
                                } else {
                                    "One-tap screen OCR & instant translate"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                    }

                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Bubble settings",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isBubbleRunning) {
                        EmeraldSuccess.copy(alpha = 0.24f)
                    } else {
                        Color.White.copy(alpha = 0.14f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isBubbleRunning) EmeraldSuccess.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.24f)
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isBubbleRunning) EmeraldSuccess else CyanAccent)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                isBubbleRunning && permissionStatus.projectionActive -> "Bubble + Screen OCR Ready"
                                isBubbleRunning -> "Bubble Active • Tap bubble to capture"
                                !permissionStatus.overlayGranted -> "Overlay permission needed"
                                else -> "Ready to launch"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onToggleBubble,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isBubbleRunning) Color(0xFFEF4444) else Color.White,
                        contentColor = if (isBubbleRunning) Color.White else HeroNavyStart
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_screen_translation_button")
                ) {
                    Icon(
                        imageVector = if (isBubbleRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBubbleRunning) "Stop Floating Bubble" else "Start Screen Translation",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionReadinessStrip(
    status: PermissionStatus,
    onOverlayClick: () -> Unit,
    onScreenCaptureClick: () -> Unit,
    onAccessibilityClick: () -> Unit,
    onInfoClick: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        PermissionChip(
            icon = Icons.Rounded.Layers,
            label = "Overlay",
            granted = status.overlayGranted,
            onClick = onOverlayClick,
            modifier = Modifier.weight(1f)
        )
        PermissionChip(
            icon = Icons.Rounded.ScreenshotMonitor,
            label = "Capture",
            granted = status.projectionActive,
            onClick = onScreenCaptureClick,
            modifier = Modifier.weight(1f)
        )
        PermissionChip(
            icon = Icons.Rounded.AccessibilityNew,
            label = "Assist",
            granted = status.accessibilityEnabled,
            onClick = onAccessibilityClick,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onInfoClick)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Text("?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PermissionChip(
    icon: ImageVector,
    label: String,
    granted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (granted) {
            EmeraldSuccess.copy(alpha = 0.13f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (granted) EmeraldSuccess.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (granted) EmeraldSuccess else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickModesRow(
    onVoiceClick: () -> Unit,
    onImageClick: () -> Unit,
    onScreenGuideClick: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        QuickActionTile(
            icon = Icons.Rounded.Mic,
            title = "Voice",
            subtitle = "Speak & hear",
            accent = CobaltPrimary,
            onClick = onVoiceClick,
            modifier = Modifier
                .weight(1f)
                .testTag("voice_translate_button")
        )
        QuickActionTile(
            icon = Icons.Rounded.ImageSearch,
            title = "Image OCR",
            subtitle = "Scan photo",
            accent = CyanAccent,
            onClick = onImageClick,
            modifier = Modifier
                .weight(1f)
                .testTag("image_translate_button")
        )
        QuickActionTile(
            icon = Icons.Rounded.TouchApp,
            title = "Tap Guide",
            subtitle = "Overlay flow",
            accent = EmeraldSuccess,
            onClick = onScreenGuideClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickInlineTranslatorCard(
    input: String,
    onInputChange: (String) -> Unit,
    isTranslating: Boolean,
    output: TranslationOutput?,
    error: String?,
    onTranslate: () -> Unit,
    onClear: () -> Unit,
    onSpeak: (String, String) -> Unit,
    onToggleFavorite: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = CobaltPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Instant Text Translator",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (input.isNotEmpty() || output != null) {
                    TextButton(onClick = onClear) {
                        Text("Clear")
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = { Text("Enter or paste text to translate...") },
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                trailingIcon = {
                    IconButton(
                        onClick = onTranslate,
                        enabled = input.isNotBlank() && !isTranslating,
                        modifier = Modifier.testTag("quick_translate_submit")
                    ) {
                        if (isTranslating) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Translate text",
                                tint = if (input.isNotBlank()) CobaltPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_translate_input")
            )

            AnimatedVisibility(visible = error != null) {
                Text(
                    text = error.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            AnimatedVisibility(visible = output != null) {
                output?.let { res ->
                    Spacer(modifier = Modifier.height(12.dp))
                    TranslationItemCard(
                        originalText = res.originalText,
                        translatedText = res.translatedText,
                        detectedSourceCode = res.detectedSourceCode,
                        targetLanguageCode = res.targetLanguageCode,
                        modeLabel = res.mode.label,
                        isFavorite = res.isFavorite,
                        onSpeak = { onSpeak(res.translatedText, res.targetLanguageCode) },
                        onToggleFavorite = onToggleFavorite
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoiceTranslationSheet(
    isListening: Boolean,
    recognizedSpeech: String,
    speechError: String?,
    output: TranslationOutput?,
    isTranslating: Boolean,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSpeak: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Voice Translation",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isListening) "Listening now..." else "Tap the microphone to speak",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(
                        if (isListening) Color(0xFFEF4444) else CobaltPrimary
                    )
                    .clickable {
                        if (isListening) onStopListening() else onStartListening()
                    }
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isListening) "Stop listening" else "Start listening",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }

            if (recognizedSpeech.isNotBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "\"$recognizedSpeech\"",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }

            if (speechError != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = speechError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (isTranslating) {
                Spacer(modifier = Modifier.height(16.dp))
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }

            if (output != null && output.mode == TranslationSourceMode.VOICE) {
                Spacer(modifier = Modifier.height(16.dp))
                TranslationItemCard(
                    originalText = output.originalText,
                    translatedText = output.translatedText,
                    detectedSourceCode = output.detectedSourceCode,
                    targetLanguageCode = output.targetLanguageCode,
                    modeLabel = "Voice",
                    isFavorite = output.isFavorite,
                    onSpeak = { onSpeak(output.translatedText, output.targetLanguageCode) },
                    onToggleFavorite = {}
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImageTranslationSheet(
    state: ImageTranslationState,
    targetLanguageCode: String,
    onSpeak: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Image OCR Translation",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close image translation")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            AsyncImage(
                model = state.imageUri,
                contentDescription = "Selected image for OCR translation",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )

            Spacer(modifier = Modifier.height(14.dp))

            when {
                state.isProcessing -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Scanning text with ML Kit OCR...")
                    }
                }

                state.error != null -> {
                    Text(
                        text = state.error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                state.combinedTranslated.isNotBlank() -> {
                    Text(
                        text = "Detected ${state.blocks.size} text block(s) → ${SupportedLanguage.fromCode(targetLanguageCode).displayName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        items(state.blocks, key = { it.id }) { block ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = block.originalText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = block.translatedText ?: block.originalText,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onSpeak(
                                                block.translatedText ?: block.originalText,
                                                targetLanguageCode
                                            )
                                        }
                                    ) {
                                        Text("Listen")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
