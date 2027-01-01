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
            "torch" -> hasAny(
                text, "torch on", "torch off", "flashlight on", "flashlight off",
                "flashlight chalu", "flash chalu", "flash band", "torch jala", "torch bujha"
            )
            "open_app" -> startsWithAny(text, "open ", "launch ", "start ", "khol ", "kholo ")
            "dial" -> startsWithAny(text, "call ", "dial ", "phone lagao", "number milao")
            "sms" -> startsWithAny(text, "send sms", "send message", "sms bhejo", "message bhejo", "text ")
            "whatsapp" -> startsWithAny(text, "send whatsapp", "whatsapp par message", "whatsapp message", "open whatsapp")
            "alarm" -> startsWithAny(text, "set alarm", "alarm set", "alarm laga", "wake me") ||
                text.contains("alarm for ") || text.contains("alarm at ")
            "timer" -> startsWithAny(text, "set timer", "start timer", "timer laga", "timer for ") ||
                text.contains(" timer for ") || text.contains(" timer laga")
            "search" -> startsWithAny(text, "search ", "google ", "google pe ", "dhundo ", "dhundho ", "khojo ")
            "open_url" -> startsWithAny(text, "open link", "open website", "website kholo", "link kholo", "url kholo")
            "maps" -> startsWithAny(text, "open maps", "navigate to ", "directions to ", "location kholo") ||
                text.contains("raasta batao")
            "volume" -> startsWithAny(
                text, "volume up", "volume down", "volume mute", "mute volume",
                "awaaz badhao", "awaaz kam", "sound mute"
            )
            "add_note" -> startsWithAny(text, "save note", "add note", "note banao", "note likho", "note save")
            "remember" -> startsWithAny(text, "remember ", "yaad rakh", "memory mein save")
            else -> false
        }
    }

    private fun hasAny(text: String, vararg terms: String): Boolean =
        terms.any { text.contains(it) }

    private fun startsWithAny(text: String, vararg terms: String): Boolean =
        terms.any { text.startsWith(it) }
}
