package com.nova.aiassistant.actions

import java.util.Locale

/**
 * Defense-in-depth: a model-produced action tag is executable only when the
 * user's own latest message explicitly asks for that category of action.
 */
object ActionIntentPolicy {
    fun isExplicitlyRequested(actionType: String, userMessage: String): Boolean {
        val text = userMessage.trim().lowercase(Locale.ROOT)
        if (text.isBlank()) return false

        return when (actionType.trim().lowercase(Locale.ROOT)) {
            "torch" -> hasAny(text, "torch", "flashlight", "flash light", "flash-light", "flash chalu", "flash band")
            "open_app" -> startsOrContains(text, "open ", "launch ", "start ", "khol ", "kholo ", "open karo")
            "dial" -> startsOrContains(text, "call ", "dial ", "number milao", "phone lagao")
            "sms" -> hasAny(text, "sms", "text message", "send message", "message bhejo", "message send")
            "whatsapp" -> hasAny(text, "whatsapp") && hasAny(text, "send", "message", "bhejo", "open", "kholo")
            "alarm" -> hasAny(text, "alarm", "wake me", "uthne ke liye", "uthana")
            "timer" -> hasAny(text, "timer", "countdown")
            "search" -> hasAny(text, "search", "google", "dhundo", "dhundho", "khojo")
            "open_url" -> hasAny(text, "open link", "open website", "website kholo", "link kholo", "url kholo")
            "maps" -> hasAny(text, "maps", "map", "navigate", "directions", "raasta bata", "location kholo")
            "volume" -> hasAny(text, "volume", "sound", "mute", "silent", "awaaz")
            "add_note" -> hasAny(text, "save note", "add note", "note banao", "note likho", "note save")
            "remember" -> hasAny(text, "remember", "yaad rakh", "yaad rakhna", "memory mein save")
            else -> false
        }
    }

    private fun hasAny(text: String, vararg terms: String): Boolean =
        terms.any { text.contains(it) }

    private fun startsOrContains(text: String, vararg terms: String): Boolean =
        terms.any { text.startsWith(it) || text.contains(it) }
}
