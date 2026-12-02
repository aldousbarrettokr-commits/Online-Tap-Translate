package com.example.accessibility

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.model.DetectedTextBlock
import java.lang.ref.WeakReference
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TapTranslateAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally passive: TapTranslate only reads visible nodes when explicitly triggered by the user.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
        _isConnected.value = false
    }

    fun extractVisibleTextBlocks(excludePackage: String): List<DetectedTextBlock> {
        val collected = mutableListOf<DetectedTextBlock>()
        val seenTexts = HashSet<String>()

        val windowRoots = windows
            ?.filter { window ->
                val rootPkg = window.root?.packageName?.toString()
                rootPkg != null && rootPkg != excludePackage
            }
            ?.mapNotNull { it.root }
            .orEmpty()

        val rootsToInspect = if (windowRoots.isNotEmpty()) {
            windowRoots
        } else {
            listOfNotNull(rootInActiveWindow).filter {
                it.packageName?.toString() != excludePackage
            }
        }

        for (root in rootsToInspect) {
            traverseNode(root, collected, seenTexts)
        }

        return collected
            .sortedWith(compareBy({ it.boundingBox.top }, { it.boundingBox.left }))
    }

    private fun traverseNode(
        node: AccessibilityNodeInfo?,
        output: MutableList<DetectedTextBlock>,
        seenKeys: MutableSet<String>
    ) {
        if (node == null || !node.isVisibleToUser) return

        val textValue = node.text?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: node.contentDescription?.toString()?.trim()
                ?.takeIf { it.isNotEmpty() && node.childCount == 0 }

        if (!textValue.isNullOrBlank()) {
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            if (bounds.width() > 8 && bounds.height() > 8) {
                val dedupeKey = "${textValue}_${bounds.left}_${bounds.top}"
                if (seenKeys.add(dedupeKey)) {
                    output.add(
                        DetectedTextBlock(
                            id = UUID.randomUUID().toString(),
                            originalText = textValue,
                            boundingBox = bounds
                        )
                    )
                }
            }
        }

        for (i in 0 until node.childCount) {
            traverseNode(node.getChild(i), output, seenKeys)
        }
    }

    companion object {
        private var instanceRef: WeakReference<TapTranslateAccessibilityService>? = null

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun getInstance(): TapTranslateAccessibilityService? = instanceRef?.get()
    }
}
