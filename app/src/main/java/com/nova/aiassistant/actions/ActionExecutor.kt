package com.nova.aiassistant.actions

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import com.nova.aiassistant.data.ActionResultBadge
import com.nova.aiassistant.data.NovaDatabase
import org.json.JSONObject
import java.net.URLEncoder
import java.net.URI
import java.util.Locale

data class ParsedAiOutput(
    val cleanText: String,
    val actionJson: JSONObject?
)

class ActionExecutor(
    private val context: Context,
    private val database: NovaDatabase
) {
    private val actionRegex = Regex("""\[\[ACTION:(\{.*?\})\]\]""", setOf(RegexOption.DOT_MATCHES_ALL))

    fun parseAiOutput(raw: String): ParsedAiOutput {
        val match = actionRegex.find(raw)
        if (match == null) {
            return ParsedAiOutput(cleanText = raw.trim(), actionJson = null)
        }
        val jsonObj = runCatching { JSONObject(match.groupValues[1]) }.getOrNull()
        val cleaned = raw.replace(match.value, "").trim()
        return ParsedAiOutput(cleanText = cleaned, actionJson = jsonObj)
    }

    /**
     * Handles obvious local commands even when no API key is configured.
     * Returns null if input should be handled by the AI brain.
     */
    fun tryOfflineCommand(input: String): Pair<String, ActionResultBadge>? {
        val lower = input.trim().lowercase(Locale.getDefault())

        return when {
            lower.startsWith("torch on") || lower.startsWith("flashlight on") ||
                lower.startsWith("flash light on") || lower.startsWith("turn on torch") ||
                lower.startsWith("turn on flashlight") || lower.startsWith("torch chalu") ||
                lower.startsWith("flashlight chalu") || lower.startsWith("torch jala") -> {
                val badge = execute(JSONObject().put("type", "torch").put("state", "on"))
                Pair(if (badge.success) "Torch ON kar di hai." else badge.detail, badge)
            }

            lower.startsWith("torch off") || lower.startsWith("flashlight off") ||
                lower.startsWith("flash light off") || lower.startsWith("turn off torch") ||
                lower.startsWith("turn off flashlight") || lower.startsWith("torch band") ||
                lower.startsWith("flashlight band") || lower.startsWith("torch bujha") -> {
                val badge = execute(JSONObject().put("type", "torch").put("state", "off"))
                Pair(if (badge.success) "Torch OFF kar di hai." else badge.detail, badge)
            }

            lower.startsWith("open ") || lower.endsWith(" kholo") || lower.endsWith(" open karo") -> {
                val appName = lower
                    .removePrefix("open ")
                    .removeSuffix(" open karo")
                    .removeSuffix(" kholo")
                    .trim()
                if (appName.isNotBlank()) {
                    val badge = execute(JSONObject().put("type", "open_app").put("app", appName))
                    Pair(if (badge.success) "$appName open kar raha hoon." else badge.detail, badge)
                } else null
            }

            (lower.startsWith("volume mute") || lower.startsWith("mute volume") || lower.startsWith("volume silent")) -> {
                val badge = execute(JSONObject().put("type", "volume").put("level", "mute"))
                Pair(if (badge.success) "Volume mute kar diya hai." else badge.detail, badge)
            }

            (lower.startsWith("volume max") || lower.startsWith("volume full")) -> {
                val badge = execute(JSONObject().put("type", "volume").put("level", "max"))
                Pair(if (badge.success) "Volume full kar diya hai." else badge.detail, badge)
            }

            (lower.startsWith("volume up") || lower.startsWith("volume badha") || lower.startsWith("awaaz badhao")) -> {
                val badge = execute(JSONObject().put("type", "volume").put("level", "up"))
                Pair(if (badge.success) "Volume badha diya hai." else badge.detail, badge)
            }

            (lower.startsWith("volume down") || lower.startsWith("volume kam") || lower.startsWith("awaaz kam")) -> {
                val badge = execute(JSONObject().put("type", "volume").put("level", "down"))
                Pair(if (badge.success) "Volume kam kar diya hai." else badge.detail, badge)
            }

            lower.startsWith("set alarm") || lower.startsWith("alarm set") || lower.startsWith("alarm laga") || lower.startsWith("alarm for") || lower.startsWith("alarm at") -> {
                val m = Regex("""(\d{1,2})(?::(\d{2}))?""").find(lower)
                if (m != null) {
                    var hour = m.groupValues[1].toIntOrNull() ?: 7
                    val minute = m.groupValues[2].toIntOrNull() ?: 0
                    if ((lower.contains("sham") || lower.contains("raat") || lower.contains("pm")) && hour < 12) {
                        hour += 12
                    }
                    if (lower.contains("subah") || lower.contains("am")) {
                        if (hour == 12) hour = 0
                    }
                    val badge = execute(
                        JSONObject().put("type", "alarm").put("hour", hour).put("minute", minute).put("label", "My Laddoo Alarm")
                    )
                    Pair(if (badge.success) "Clock app mein alarm confirm karo." else badge.detail, badge)
                } else null
            }

            lower.startsWith("set timer") || lower.startsWith("start timer") || lower.startsWith("timer for") || lower.startsWith("timer laga") -> {
                val m = Regex("""(\d+)\s*(min|minute|minutes|sec|second|seconds|ghanta|hour)?""").find(lower)
                if (m != null) {
                    val value = m.groupValues[1].toIntOrNull() ?: 1
                    val unit = m.groupValues[2]
                    val seconds = when {
                        unit.startsWith("sec") -> value
                        unit.startsWith("ghant") || unit.startsWith("hour") -> value * 3600
                        else -> value * 60
                    }
                    val badge = execute(JSONObject().put("type", "timer").put("seconds", seconds).put("label", "My Laddoo Timer"))
                    Pair(if (badge.success) "Clock app mein timer confirm karo." else badge.detail, badge)
                } else null
            }

            lower.startsWith("call ") || lower.startsWith("dial ") -> {
                val digits = lower.removePrefix("call ").removePrefix("dial ").filter { it.isDigit() || it == '+' }
                if (digits.length >= 3) {
                    val badge = execute(JSONObject().put("type", "dial").put("number", digits))
                    Pair("Dialer open kar diya: $digits", badge)
                } else null
            }

            lower.startsWith("note ") || lower.startsWith("note:") -> {
                val trimmedInput = input.trim()
                val content = if (lower.startsWith("note:")) trimmedInput.substringAfter(":").trim() else trimmedInput.substringAfter(" ", "").trim()
                if (content.isNotBlank()) {
                    val badge = execute(
                        JSONObject()
                            .put("type", "add_note")
                            .put("title", content.take(28))
                            .put("content", content)
                    )
                    Pair("Note save kar diya: \"$content\"", badge)
                } else null
            }

            lower.startsWith("search ") ||
                lower.startsWith("google ") ||
                lower.contains(" search karo") ||
                lower.contains(" search kro") ||
                lower.contains("google pe ") -> {
                val query = input.trim()
                    .replace(Regex("(?i)^(google|search)\\s+(pe|par|for|karo|kro)?\\s*"), "")
                    .replace(Regex("(?i)\\s+(search karo|search kro|google karo)$"), "")
                    .trim()
                if (query.isNotBlank()) {
                    val badge = execute(JSONObject().put("type", "search").put("query", query))
                    Pair(if (badge.success) "Google pe \"$query\" search kar raha hoon." else badge.detail, badge)
                } else null
            }

            else -> null
        }
    }

    fun execute(action: JSONObject): ActionResultBadge {
        val type = action.optString("type").lowercase(Locale.getDefault())
        return runCatching {
            when (type) {
                "torch" -> toggleTorch(action.optString("state", "on").equals("on", ignoreCase = true))
                "open_app" -> openApp(action.optString("app"))
                "dial" -> openDialer(action.optString("number"))
                "sms" -> openSms(action.optString("number"), action.optString("message"))
                "whatsapp" -> openWhatsApp(action.optString("number"), action.optString("message"))
                "alarm" -> setAlarm(
                    hour = action.optInt("hour", 7),
                    minute = action.optInt("minute", 0),
                    label = action.optString("label", "My Laddoo Alarm")
                )
                "timer" -> setTimer(
                    seconds = action.optInt("seconds", 60),
                    label = action.optString("label", "My Laddoo Timer")
                )
                "search" -> webSearch(action.optString("query"))
                "open_url" -> openUrl(action.optString("url"))
                "maps" -> openMaps(action.optString("query"))
                "volume" -> adjustVolume(action.optString("level", "up"))
                "add_note" -> {
                    val title = action.optString("title", "Quick Note").ifBlank { "Quick Note" }
                    val content = action.optString("content", title)
                    database.insertNote(title, content)
                    ActionResultBadge("Note Saved", title, true)
                }
                "remember" -> {
                    val fact = action.optString("fact").trim()
                    if (fact.isNotBlank()) {
                        database.insertMemory(fact)
                        ActionResultBadge("Memory Saved", fact, true)
                    } else {
                        ActionResultBadge("Memory Failed", "Blank fact received", false)
                    }
                }
                else -> ActionResultBadge("Unknown Action", "Type: $type", false)
            }
        }.getOrElse { e ->
            ActionResultBadge("Action Failed", e.message ?: "Could not execute action", false)
        }
    }

    private fun toggleTorch(turnOn: Boolean): ActionResultBadge {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return ActionResultBadge("Torch Error", "Flashlight hardware not found", false)

        cm.setTorchMode(cameraId, turnOn)
        return ActionResultBadge(
            label = if (turnOn) "Torch ON" else "Torch OFF",
            detail = "Flashlight updated",
            success = true
        )
    }

    private fun openApp(appQueryRaw: String): ActionResultBadge {
        val query = appQueryRaw.trim().lowercase(Locale.getDefault())
        if (query.isBlank()) return ActionResultBadge("Open App", "App name missing", false)

        if (query.contains("setting")) {
            val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return ActionResultBadge("Opened App", "Settings", true)
        }

        val pm = context.packageManager
        val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = pm.queryIntentActivities(launchIntent, PackageManager.MATCH_ALL)

        val match = activities.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase(Locale.getDefault())
            val pkg = info.activityInfo.packageName.lowercase(Locale.getDefault())
            label == query || label.contains(query) || pkg.contains(query)
        }

        return if (match != null) {
            val intent = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                val appLabel = match.loadLabel(pm).toString()
                ActionResultBadge("Opened App", appLabel, true)
            } else {
                ActionResultBadge("Open App", "Launch intent unavailable", false)
            }
        } else {
            ActionResultBadge("App Not Found", "Could not find \"$appQueryRaw\"", false)
        }
    }

    private fun openDialer(number: String): ActionResultBadge {
        val clean = number.trim()
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ActionResultBadge("Dialer Opened", clean.ifEmpty { "Ready to dial" }, true)
    }

    private fun openSms(number: String, message: String): ActionResultBadge {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${number.trim()}")).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return ActionResultBadge("SMS Ready", number.ifBlank { "Choose contact" }, true)
    }

    private fun openWhatsApp(number: String, message: String): ActionResultBadge {
        val digits = number.filter { it.isDigit() }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = if (digits.isNotEmpty()) {
            Uri.parse("https://wa.me/$digits?text=$encoded")
        } else {
            Uri.parse("https://api.whatsapp.com/send?text=$encoded")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ActionResultBadge("WhatsApp Opened", "Ready to send", true)
    }

    private fun setAlarm(hour: Int, minute: Int, label: String): ActionResultBadge {
        val safeHour = hour.coerceIn(0, 23)
        val safeMin = minute.coerceIn(0, 59)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, safeHour)
            putExtra(AlarmClock.EXTRA_MINUTES, safeMin)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        val formatted = String.format(Locale.getDefault(), "%02d:%02d", safeHour, safeMin)
        return ActionResultBadge("Alarm Screen Opened", "$formatted • confirm this alarm in your Clock app", true)
    }

    private fun setTimer(seconds: Int, label: String): ActionResultBadge {
        val safeSec = seconds.coerceAtLeast(1)
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, safeSec)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return ActionResultBadge("Timer Screen Opened", "${safeSec}s • confirm this timer in your Clock app", true)
    }

    private fun webSearch(query: String): ActionResultBadge {
        val clean = query.trim()
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val started = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        return if (started) {
            ActionResultBadge("Web Search", clean, true)
        } else {
            ActionResultBadge("Browser Not Found", "Could not open Google search", false)
        }
    }

    private fun openUrl(rawUrl: String): ActionResultBadge {
        val fixed = normalizeHttpUrl(rawUrl)
            ?: return ActionResultBadge("Invalid Link", "Only valid HTTP/HTTPS links can be opened", false)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(fixed))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ActionResultBadge("Opened Link", fixed, true)
    }

    companion object {
        /** Reject unsafe schemes, malformed URLs, and credential-bearing URLs. */
        internal fun normalizeHttpUrl(rawUrl: String): String? {
            val trimmed = rawUrl.trim()
            if (trimmed.isBlank() || trimmed.any { it.isWhitespace() }) return null

            // Do not turn file:, javascript:, content:, intent:, or other explicit schemes
            // into apparently-safe HTTPS URLs by blindly prefixing them.
            val schemeMatch = Regex("^([A-Za-z][A-Za-z0-9+.-]*):").find(trimmed)
            if (schemeMatch != null) {
                val explicitScheme = schemeMatch.groupValues[1].lowercase(Locale.ROOT)
                val remainder = trimmed.substring(schemeMatch.range.last + 1)
                val looksLikeHostPort = remainder.matches(Regex("""\d+(?:/.*)?"""))
                if (!looksLikeHostPort && explicitScheme !in setOf("http", "https")) return null
            }

            val candidate = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
                trimmed
            } else {
                "https://$trimmed"
            }
            val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            if (scheme != "http" && scheme != "https") return null
            if (uri.host.isNullOrBlank() || uri.userInfo != null) return null
            return uri.toASCIIString()
        }
    }

    private fun openMaps(query: String): ActionResultBadge {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ActionResultBadge("Maps Opened", query.trim(), true)
    }

    private fun adjustVolume(level: String): ActionResultBadge {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val stream = AudioManager.STREAM_MUSIC
        when (level.lowercase(Locale.ROOT)) {
            "up" -> am.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
            "down" -> am.adjustStreamVolume(stream, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
            "mute" -> am.setStreamVolume(stream, 0, AudioManager.FLAG_SHOW_UI)
            "max" -> am.setStreamVolume(stream, am.getStreamMaxVolume(stream), AudioManager.FLAG_SHOW_UI)
            else -> return ActionResultBadge("Volume Not Changed", "Unsupported volume level", false)
        }
        return ActionResultBadge("Volume Updated", level.uppercase(Locale.ROOT), true)
    }
}
