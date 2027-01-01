package com.nova.aiassistant.actions

import java.util.Locale

/**
 * Defense-in-depth: a model-produced action tag is executable only when the
 * user's own latest message explicitly asks for that category of action.
 *
 * Supports both English (SVO: "open YouTube", "set alarm") and Hindi/Hinglish
 * (SOV: "YouTube kholo", "Subah 7 baje ka alarm lagao").
 */
object ActionIntentPolicy {
    fun isExplicitlyRequested(actionType: String, userMessage: String): Boolean {
        val text = userMessage.trim().lowercase(Locale.ROOT)
        if (text.isBlank()) return false

        return when (actionType.trim().lowercase(Locale.ROOT)) {
            "torch" -> hasAny(
                text, "torch on", "torch off", "flashlight on", "flashlight off",
                "flashlight chalu", "flashlight band", "flash chalu", "flash band",
                "torch jala", "torch bujha", "torch band", "torch chalu"
            )
            "open_app" -> startsWithAny(text, "open ", "launch ", "start ", "khol ", "kholo ") ||
                hasAny(text, " kholo", " khol do", " open karo", " launch karo")
            "dial" -> startsWithAny(text, "call ", "dial ", "phone lagao", "number milao") ||
                hasAny(text, "call karo", "call lagao", "phone karo", "phone lagao", "dial karo", "number milao")
            "sms" -> startsWithAny(text, "send sms", "send message", "sms bhejo", "message bhejo", "text ") ||
                hasAny(text, "sms bhejo", "sms send", "message bhejo")
            "whatsapp" -> startsWithAny(text, "send whatsapp", "whatsapp par message", "whatsapp message", "open whatsapp") ||
                hasAny(text, "whatsapp par message", "whatsapp pe message", "whatsapp message", "whatsapp kholo", "whatsapp bhejo")
            "alarm" -> startsWithAny(text, "set alarm", "alarm set", "alarm laga", "wake me") ||
                hasAny(
                    text, "alarm lagao", "alarm laga do", "alarm laga de", "alarm set karo",
                    "alarm for ", "alarm at ", "baje ka alarm", "baje alarm", "set an alarm"
                )
            "timer" -> startsWithAny(text, "set timer", "start timer", "timer laga", "timer for ") ||
                hasAny(text, "timer for ", "timer laga", "timer set karo", "timer start karo", "ka timer")
            "search" -> startsWithAny(text, "search ", "google ", "google pe ", "dhundo ", "dhundho ", "khojo ") ||
                hasAny(text, "google search", "search karo", "dhundo", "dhundho")
            "open_url" -> startsWithAny(text, "open link", "open website", "website kholo", "link kholo", "url kholo") ||
                hasAny(text, "link kholo", "website kholo", "url kholo")
            "maps" -> startsWithAny(text, "open maps", "navigate to ", "directions to ", "location kholo") ||
                hasAny(text, "raasta batao", "maps kholo", "directions")
            "volume" -> startsWithAny(
                text, "volume up", "volume down", "volume mute", "mute volume",
                "awaaz badhao", "awaaz kam", "sound mute"
            ) || hasAny(text, "volume up", "volume down", "volume mute", "awaaz badhao", "awaaz kam", "mute karo")
            "add_note" -> startsWithAny(text, "save note", "add note", "note:", "note ", "note banao", "note likho", "note save") ||
                hasAny(text, "note banao", "note likho", "note save karo", "note add karo")
            "remember" -> startsWithAny(text, "remember ", "yaad rakh", "memory mein save") ||
                hasAny(text, "yaad rakhna", "yaad rakh lo", "memory mein save")
            else -> false
        }
    }

    private fun hasAny(text: String, vararg terms: String): Boolean =
        terms.any { text.contains(it) }

    private fun startsWithAny(text: String, vararg terms: String): Boolean =
        terms.any { text.startsWith(it) }
}
