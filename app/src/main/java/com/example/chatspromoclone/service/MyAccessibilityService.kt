package com.example.chatspromoclone.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.chatspromoclone.data.DataManager

class MyAccessibilityService : AccessibilityService() {

    companion object {
        private const val WHATSAPP_PACKAGE = "com.whatsapp"

        /**
         * Matches international or local phone numbers with optional leading '+'
         * and 10 to 13 digits.
         */
        val PHONE_REGEX = Regex("^\\+?[0-9]{10,13}$")

        /**
         * Checks whether MyAccessibilityService is currently enabled in Android Settings.
         */
        fun isServiceEnabled(context: Context): Boolean {
            val expectedComponent = ComponentName(context, MyAccessibilityService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                val componentName = ComponentName.unflattenFromString(splitter.next())
                if (componentName != null && componentName == expectedComponent) {
                    return true
                }
            }
            return false
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val packageName = event.packageName?.toString()
        if (packageName != WHATSAPP_PACKAGE) return

        val eventType = event.eventType
        if (eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED
        ) {
            return
        }

        val rootNode = rootInActiveWindow ?: event.source ?: return
        val discoveredNumbers = mutableSetOf<String>()

        try {
            scanNodeHierarchy(rootNode, discoveredNumbers)
            if (discoveredNumbers.isNotEmpty()) {
                DataManager.addNumbers(applicationContext, discoveredNumbers)
            }
        } finally {
            // Avoid leaking AccessibilityNodeInfo instances on older Android versions
            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
                @Suppress("DEPRECATION")
                rootNode.recycle()
            }
        }
    }

    override fun onInterrupt() {
        // No active TTS or media feedback to interrupt
    }

    private fun scanNodeHierarchy(
        node: AccessibilityNodeInfo?,
        accumulator: MutableSet<String>
    ) {
        if (node == null) return

        node.text?.toString()?.let { extractNumbersFromText(it, accumulator) }
        node.contentDescription?.toString()?.let { extractNumbersFromText(it, accumulator) }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            try {
                scanNodeHierarchy(child, accumulator)
            } finally {
                if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
                    @Suppress("DEPRECATION")
                    child.recycle()
                }
            }
        }
    }

    /**
     * Splits compound WhatsApp group participant strings (e.g. comma-separated subtitles)
     * and normalizes formatting spaces/dashes before testing against PHONE_REGEX.
     */
    private fun extractNumbersFromText(rawText: String, accumulator: MutableSet<String>) {
        if (rawText.isBlank()) return

        val segments = rawText.split(',', '\n', '•', '|', ';')
        for (segment in segments) {
            val cleaned = segment
                .trim()
                .replace(Regex("[\\s\\-().]"), "")
            if (PHONE_REGEX.matches(cleaned)) {
                accumulator.add(cleaned)
            }
        }
    }
}
