package com.example.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BubbleSize
import com.example.data.model.DetectedTextBlock
import com.example.data.model.SupportedLanguage
import com.example.data.model.TranslationOutput
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HeroNavyStart
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun FloatingBubbleView(
    bubbleSize: BubbleSize,
    opacity: Float,
    sourceCode: String,
    targetCode: String,
    isBusy: Boolean,
    onTap: () -> Unit,
    onDragDelta: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val sizeDp = bubbleSize.diameterDp.dp
    val sourceBadge = SupportedLanguage.fromCode(sourceCode).shortBadge
    val targetBadge = SupportedLanguage.fromCode(targetCode).shortBadge

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .alpha(opacity)
            .padding(4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizeDp)
                .shadow(12.dp, CircleShape, ambientColor = CobaltPrimary, spotColor = CyanAccent)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(HeroNavyStart, CobaltPrimary, CyanAccent)
                    )
                )
                .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onTap() })
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDragDelta(dragAmount.x, dragAmount.y)
                        }
                    )
                }
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(sizeDp * 0.48f)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = "TapTranslate floating bubble",
                    tint = Color.White,
                    modifier = Modifier.size(sizeDp * 0.46f)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xE60F172A),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f))
        ) {
            Text(
                text = "$sourceBadge→$targetBadge",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun QuickActionMenuOverlay(
    onTapArea: () -> Unit,
    onFullScreen: () -> Unit,
    onQuickType: () -> Unit,
    onOpenApp: () -> Unit,
    onCloseBubble: () -> Unit,
    onDismissMenu: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 10.dp,
        shadowElevation = 18.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier
            .width(236.dp)
            .padding(4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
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
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "TapTranslate",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDismissMenu,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss menu",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OverlayMenuRow(
                icon = Icons.Rounded.TouchApp,
                title = "Tap Area",
                subtitle = "Tap or drag box on text",
                accent = CobaltPrimary,
                onClick = onTapArea
            )
            OverlayMenuRow(
                icon = Icons.Rounded.Fullscreen,
                title = "Full Screen",
                subtitle = "Translate all visible text",
                accent = CyanAccent,
                onClick = onFullScreen
            )
            OverlayMenuRow(
                icon = Icons.Rounded.Keyboard,
                title = "Quick Type",
                subtitle = "Type or paste text",
                accent = EmeraldSuccess,
                onClick = onQuickType
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = onOpenApp) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Open App", fontSize = 12.sp)
                }
                TextButton(
                    onClick = onCloseBubble,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Hide Bubble", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun OverlayMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun TapSelectionReticleOverlay(
    onPointTapped: (x: Int, y: Int) -> Unit,
    onRegionDragged: (left: Int, top: Int, right: Int, bottom: Int) -> Unit,
    onCancel: () -> Unit
) {
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x36090E1A))
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { offset ->
                        onPointTapped(offset.x.roundToInt(), offset.y.roundToInt())
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        dragStart = start
                        dragCurrent = start
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        dragCurrent = change.position
                    },
                    onDragEnd = {
                        val s = dragStart
                        val e = dragCurrent
                        dragStart = null
                        dragCurrent = null
                        if (s != null && e != null) {
                            val left = min(s.x, e.x).roundToInt()
                            val top = min(s.y, e.y).roundToInt()
                            val right = max(s.x, e.x).roundToInt()
                            val bottom = max(s.y, e.y).roundToInt()
                            if (right - left > 40 && bottom - top > 40) {
                                onRegionDragged(left, top, right, bottom)
                            } else {
                                onPointTapped(e.x.roundToInt(), e.y.roundToInt())
                            }
                        }
                    },
                    onDragCancel = {
                        dragStart = null
                        dragCurrent = null
                    }
                )
            }
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                color = CyanAccent.copy(alpha = 0.65f),
                style = Stroke(width = 6f)
            )
            val s = dragStart
            val e = dragCurrent
            if (s != null && e != null) {
                val left = min(s.x, e.x)
                val top = min(s.y, e.y)
                val width = kotlin.math.abs(e.x - s.x)
                val height = kotlin.math.abs(e.y - s.y)
                drawRect(
                    color = CobaltPrimary.copy(alpha = 0.2f),
                    topLeft = Offset(left, top),
                    size = Size(width, height)
                )
                drawRect(
                    color = CyanAccent,
                    topLeft = Offset(left, top),
                    size = Size(width, height),
                    style = Stroke(
                        width = 5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f))
                    )
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xEB0F172A),
            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp, start = 16.dp, end = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CropFree,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Tap any text or drag a box",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = onCancel,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFCA5A5))
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
fun FullScreenTranslatedOverlay(
    blocks: List<DetectedTextBlock>,
    targetLanguageCode: String,
    onBlockClick: (DetectedTextBlock) -> Unit,
    onClose: () -> Unit
) {
    val density = LocalDensity.current
    val targetLabel = SupportedLanguage.fromCode(targetLanguageCode).displayName

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x52090E1A))
    ) {
        blocks.forEach { block ->
            val translated = block.translatedText ?: return@forEach
            val offsetX = block.boundingBox.left.coerceAtLeast(8)
            val offsetY = block.boundingBox.top.coerceAtLeast(96)
            val maxW = with(density) { block.boundingBox.width().coerceAtLeast(180).toDp() }
                .coerceAtMost(300.dp)

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xED0F172A),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.55f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
                    .widthIn(min = 56.dp, max = maxW)
                    .clickable { onBlockClick(block) }
            ) {
                Text(
                    text = translated,
                    color = Color.White,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xF00F172A),
            border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.6f)),
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 44.dp, start = 16.dp, end = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${blocks.size} blocks → $targetLabel",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = onClose,
                    colors = ButtonDefaults.textButtonColors(contentColor = CyanAccent)
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
fun OverlayTranslationPopupCard(
    output: TranslationOutput?,
    errorMessage: String?,
    isTranslating: Boolean,
    isSpeaking: Boolean,
    onCopy: (String) -> Unit,
    onSpeak: (String, String) -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectTargetLanguage: (String) -> Unit,
    onTapAnother: () -> Unit,
    onClose: () -> Unit
) {
    var expanded by remember { mutableStateOf(true) }
    var showOriginal by remember { mutableStateOf(true) }
    var copied by remember { mutableStateOf(false) }
    var showLanguageChips by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        tonalElevation = 10.dp,
        shadowElevation = 20.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier
            .widthIn(min = 290.dp, max = 356.dp)
            .padding(8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (output != null) {
                    val srcLang = SupportedLanguage.fromCode(output.detectedSourceCode)
                    val tgtLang = SupportedLanguage.fromCode(output.targetLanguageCode)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                            .clickable { showLanguageChips = !showLanguageChips }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = srcLang.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(13.dp)
                        )
                        Text(
                            text = tgtLang.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Text(
                        text = "TapTranslate",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "Minimize popup" else "Expand popup"
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close translation popup"
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showLanguageChips && output != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .horizontalScroll(rememberScrollState())
                ) {
                    SupportedLanguage.ALL.take(10).forEach { lang ->
                        val selected = lang.code == output?.targetLanguageCode
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) CobaltPrimary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable {
                                showLanguageChips = false
                                onSelectTargetLanguage(lang.code)
                            }
                        ) {
                            Text(
                                text = lang.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                isTranslating -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Recognizing and translating...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                errorMessage != null -> {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = onTapAnother, modifier = Modifier.fillMaxWidth()) {
                        Text("Try Another Area")
                    }
                }

                output != null -> {
                    AnimatedVisibility(
                        visible = expanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column {
                            if (showOriginal) {
                                Text(
                                    text = output.originalText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showOriginal = false }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = output.translatedText,
                            style = if (expanded) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalIconButton(
                                onClick = {
                                    onCopy(output.translatedText)
                                    copied = true
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy translation",
                                    tint = if (copied) EmeraldSuccess else MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            FilledTonalIconButton(
                                onClick = { onSpeak(output.translatedText, output.targetLanguageCode) },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Listen to translation",
                                    tint = if (isSpeaking) CobaltPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            FilledTonalIconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = if (output.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "Toggle favorite",
                                    tint = if (output.isFavorite) AmberHighlight else MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        TextButton(onClick = onTapAnother) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tap Again", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OverlayQuickInputCard(
    targetLanguageCode: String,
    onTranslate: (String) -> Unit,
    onClose: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val targetName = SupportedLanguage.fromCode(targetLanguageCode).displayName

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 10.dp,
        shadowElevation = 20.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier
            .widthIn(min = 290.dp, max = 356.dp)
            .padding(8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Quick Translate → $targetName",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close quick translate")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Type or paste text to translate...") },
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { if (input.isNotBlank()) onTranslate(input) },
                enabled = input.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Translate Now")
            }
        }
    }
}
