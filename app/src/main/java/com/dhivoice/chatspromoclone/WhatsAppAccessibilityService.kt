package com.dhivoice.chatspromoclone

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class WhatsAppAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val rootNode = rootInActiveWindow ?: return
        val foundSet = mutableSetOf<String>()
        traverseNode(rootNode, foundSet)

        if (foundSet.isNotEmpty()) {
            val prefs = getSharedPreferences("ChatspromoPrefs", Context.MODE_PRIVATE)
            val existing = prefs.getStringSet("extracted_contacts", emptySet()) ?: emptySet()
            val combined = (existing + foundSet).toSet()

            prefs.edit().putStringSet("extracted_contacts", combined).apply()

            val updateIntent = Intent(ACTION_CONTACTS_UPDATED).apply {
                setPackage(packageName)
                putExtra("count", combined.size)
            }
            sendBroadcast(updateIntent)
        }
    }

    private fun traverseNode(node: AccessibilityNodeInfo, results: MutableSet<String>) {
        val text = node.text?.toString()?.trim()
        val desc = node.contentDescription?.toString()?.trim()

        cleanAndAdd(text, results)
        cleanAndAdd(desc, results)

        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { traverseNode(it, results) }
        }
    }

    private fun cleanAndAdd(raw: String?, results: MutableSet<String>) {
        if (raw.isNullOrBlank()) return

        // Pattern to match phone numbers
        val regex = Regex("[+]?[0-9][0-9\\s-]{8,15}[0-9]")
        val matches = regex.findAll(raw)
        for (match in matches) {
            val cleaned = match.value.replace(Regex("[^0-9+]"), "")
            if (cleaned.length in 10..15) {
                results.add(cleaned)
            }
        }
    }

    override fun onInterrupt() {}

    override fun onServiceConnected() {
        super.onServiceConnected()
        isServiceRunning = true
    }

    override fun onDestroy() {
        super.onDestroy()
        isServiceRunning = false
    }

    companion object {
        const val ACTION_CONTACTS_UPDATED = "com.dhivoice.chatspromoclone.CONTACTS_UPDATED"
        var isServiceRunning = false
    }
}