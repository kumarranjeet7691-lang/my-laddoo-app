package com.nova.aiassistant.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.aiassistant.ai.ProviderCapabilityRegistry
import com.nova.aiassistant.data.AiProvider
import com.nova.aiassistant.security.AppLockPinStore
import com.nova.aiassistant.security.SecureKeyStore
import com.nova.aiassistant.data.AppSettings
import com.nova.aiassistant.data.MemoryFact
import com.nova.aiassistant.ui.theme.LaddooThemeId
import com.nova.aiassistant.ui.theme.NovaBg
import com.nova.aiassistant.ui.theme.NovaBorder
import com.nova.aiassistant.ui.theme.NovaCyan
import com.nova.aiassistant.ui.theme.NovaEmerald
import com.nova.aiassistant.ui.theme.NovaRose
import com.nova.aiassistant.ui.theme.NovaSurface
import com.nova.aiassistant.ui.theme.NovaSurfaceHigh
import com.nova.aiassistant.ui.theme.NovaTextPrimary
import com.nova.aiassistant.ui.theme.NovaTextSecondary

@Composable
fun SettingsScreen(
    settings: AppSettings,
    memories: List<MemoryFact>,
    testStatus: String?,
    currentTheme: LaddooThemeId = LaddooThemeId.MIDNIGHT_CYAN,
    onThemeChange: (LaddooThemeId) -> Unit = {},
    onCheckUpdates: () -> Unit = {},
    onLoadProviderKey: (AiProvider) -> String,
    onSaveSettings: (AppSettings) -> Unit,
    onTestConnection: (AppSettings) -> Unit,
    onAddMemory: (String) -> Unit,
    onDeleteMemory: (Long) -> Unit
) {
    var provider by remember(settings.provider) { mutableStateOf(settings.provider) }
    var apiKey by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var model by remember(settings.model) { mutableStateOf(settings.model) }
    var baseUrl by remember(settings.baseUrl) { mutableStateOf(settings.baseUrl) }
    var voiceLocale by remember(settings.voiceLocale) { mutableStateOf(settings.voiceLocale) }
    var appLanguage by remember(settings.appLanguage) { mutableStateOf(settings.appLanguage) }
    var autoSpeak by remember(settings.autoSpeak) { mutableStateOf(settings.autoSpeak) }
    var userName by remember(settings.userName) { mutableStateOf(settings.userName) }
    var customInstructions by remember(settings.customInstructions) { mutableStateOf(settings.customInstructions) }
    var showKey by remember { mutableStateOf(false) }
    var newMemory by remember { mutableStateOf("") }
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val lockPrefs = remember { context.getSharedPreferences("laddoo_lock_prefs", Context.MODE_PRIVATE) }
    val pinStore = remember(context) { AppLockPinStore(context) }
    val backupStore = remember(context) { SecureKeyStore(context) }
    var pinCode by remember { mutableStateOf(pinStore.loadPin()) }
    var pinLockEnabled by remember {
        mutableStateOf(lockPrefs.getBoolean("pin_enabled", false) && pinCode.length == 4)
    }

    fun currentDraft() = AppSettings(
        provider = provider,
        apiKey = apiKey,
        model = model,
        baseUrl = baseUrl,
        voiceLocale = voiceLocale,
        appLanguage = appLanguage,
        autoSpeak = autoSpeak,
        userName = userName,
        customInstructions = customInstructions
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(NovaSurface)
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Text("Settings & Memory", color = NovaTextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("AI Brain, API Key, Voice & Personal Memory", color = NovaTextSecondary, fontSize = 12.sp)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionCard(title = "AI Provider") {
                AiProvider.entries.forEach { item ->
                    val selected = item == provider
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) NovaCyan.copy(alpha = 0.14f) else NovaSurfaceHigh)
                            .border(1.dp, if (selected) NovaCyan else NovaBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                provider = item
                                apiKey = onLoadProviderKey(item)
                                model = item.defaultModel
                                baseUrl = item.defaultBaseUrl
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.displayName, color = NovaTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Default: ${item.defaultModel}", color = NovaTextSecondary, fontSize = 11.sp)
                        }
                        Text(
                            text = if (item.isFreeTier) "FREE TIER" else "BYOK / PAID",
                            color = if (item.isFreeTier) NovaEmerald else NovaTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }

                Spacer(Modifier.height(6.dp))
                val caps = ProviderCapabilityRegistry.forProvider(provider).activeLabels().joinToString(" • ")
                Text(
                    text = "Supported: $caps",
                    color = NovaEmerald,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "🔐 API key encrypted at rest (Google Tink / Android Keystore)",
                    color = NovaTextSecondary,
                    fontSize = 10.sp
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key (${provider.keyHint})") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle visibility"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                val providerKeyPage = when (provider) {
                    AiProvider.GEMINI -> "https://aistudio.google.com/apikey"
                    AiProvider.GROQ -> "https://console.groq.com/keys"
                    AiProvider.OPENROUTER -> "https://openrouter.ai/settings/keys"
                    AiProvider.DEEPSEEK -> "https://platform.deepseek.com/api_keys"
                    AiProvider.QWEN -> "https://dashscope.console.aliyun.com/apiKey"
                    AiProvider.OPENAI -> "https://platform.openai.com/api-keys"
                }
                OutlinedButton(
                    onClick = {
                        runCatching { uriHandler.openUri(providerKeyPage) }
                            .onFailure { Toast.makeText(context, "Browser open nahi ho saka.", Toast.LENGTH_SHORT).show() }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Get ${provider.displayName} API Key")
                }
                Text(
                    text = if (provider.isFreeTier) {
                        "Free-tier quota provider ke account aur model ke hisaab se limited hota hai. Billing enable karna zaroori nahi—free quota khatam ho toh requests ruk sakti hain."
                    } else {
                        "Is provider par usage paid ho sakta hai. Billing aur pricing provider ke console mein verify karo."
                    },
                    color = NovaTextSecondary,
                    fontSize = 10.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSaveSettings(currentDraft()) },
                        colors = ButtonDefaults.buttonColors(containerColor = NovaCyan, contentColor = Color(0xFF041118)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Settings", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            onTestConnection(currentDraft())
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Test Key", color = NovaCyan)
                    }
                }
                if (!testStatus.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = testStatus,
                        color = if (testStatus.startsWith("Connected")) NovaEmerald else NovaTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            SectionCard(title = "Voice & Personality") {
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customInstructions,
                    onValueChange = { customInstructions = it },
                    label = { Text("Custom Instructions") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("Language", color = NovaTextSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                val appLanguages = listOf("en" to "English", "hi" to "Hindi", "hinglish" to "Hinglish")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    appLanguages.forEach { (code, label) ->
                        val active = appLanguage == code
                        Text(
                            text = label,
                            color = if (active) Color(0xFF041118) else NovaTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) NovaCyan else NovaSurfaceHigh)
                                .clickable {
                                    appLanguage = code
                                    voiceLocale = if (code == "hi") "hi-IN" else "en-IN"
                                    customInstructions = when (code) {
                                        "hi" -> "Reply clearly and naturally in Hindi (Devanagari). Be sharp, helpful, and concise."
                                        "hinglish" -> "Reply naturally in Hinglish. Be sharp, helpful, and concise."
                                        else -> "Reply clearly and naturally in proper English. Be sharp, helpful, and concise."
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Voice Language", color = NovaTextSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                val locales = listOf("en-IN" to "English (IN)", "hi-IN" to "Hindi", "en-US" to "English (US)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    locales.forEach { (tag, label) ->
                        val active = voiceLocale == tag
                        Text(
                            text = label,
                            color = if (active) Color(0xFF041118) else NovaTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) NovaCyan else NovaSurfaceHigh)
                                .clickable { voiceLocale = tag }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Speak Replies", color = NovaTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Only speak replies for voice input (silent when typing)", color = NovaTextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = autoSpeak,
                        onCheckedChange = { autoSpeak = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = NovaCyan)
                    )
                }
            }

            SectionCard(title = "Personal Memory (${memories.size})") {
                Text(
                    "Jo facts yahan save karoge, My Laddoo unhe hamesha yaad rakhega.",
                    color = NovaTextSecondary,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newMemory,
                        onValueChange = { newMemory = it },
                        placeholder = { Text("e.g. Mujhe gym subah 6 baje pasand hai") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (newMemory.isNotBlank()) {
                                onAddMemory(newMemory)
                                newMemory = ""
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add memory", tint = NovaCyan)
                    }
                }
                Spacer(Modifier.height(6.dp))
                memories.forEach { fact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NovaSurfaceHigh)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(fact.fact, color = NovaTextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteMemory(fact.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = NovaRose)
                        }
                    }
                }
            }
            SectionCard(title = "Privacy & App Lock (PIN)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("4-Digit App Lock", color = NovaTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Chats, Notes aur Period Tracker ko lock rakho", color = NovaTextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = pinLockEnabled,
                        onCheckedChange = { enabled ->
                            val savedBeforeEnable = !enabled || (pinCode.length == 4 && pinStore.savePin(pinCode))
                            if (!savedBeforeEnable) {
                                Toast.makeText(context, "Pehle 4-digit PIN save karo. Secure storage unavailable ho toh App Lock enable nahi hoga.", Toast.LENGTH_LONG).show()
                            } else if (pinStore.setEnabled(enabled)) {
                                pinLockEnabled = enabled
                                Toast.makeText(
                                    context,
                                    if (enabled) "App Lock ON" else "App Lock OFF",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(context, "PIN secure storage mein save nahi ho saka.", Toast.LENGTH_LONG).show()
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = NovaCyan)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) pinCode = it },
                    label = { Text("Set 4-Digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (pinCode.length == 4 && pinStore.savePin(pinCode)) {
                            Toast.makeText(context, "PIN securely saved!", Toast.LENGTH_SHORT).show()
                        } else if (pinCode.length != 4) {
                            Toast.makeText(context, "Exact 4 digits daalo!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Secure storage unavailable. PIN save nahi hua.", Toast.LENGTH_LONG).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NovaCyan, contentColor = Color(0xFF041118)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save PIN", fontWeight = FontWeight.Bold)
                }
            }

            SectionCard(title = "Backup & Restore (1-Tap)") {
                Text(
                    "Encrypted partial local snapshot: exam, health, expense aur diary preferences only. Chat history, Notes tasks, saved AI memories aur API keys include nahi hote. Android Keystore se encrypted hai; file app-specific storage mein hai aur app uninstall hone par delete ho sakti hai — ise full backup mat samajhna.",
                    color = NovaTextSecondary,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            runCatching {
                                val root = org.json.JSONObject()
                                listOf("laddoo_exam_prefs", "laddoo_health_prefs", "laddoo_expense_prefs", "laddoo_diary_prefs").forEach { name ->
                                    val sp = context.getSharedPreferences(name, Context.MODE_PRIVATE)
                                    val section = org.json.JSONObject()
                                    sp.all.forEach { (k, v) ->
                                        if (v is Set<*>) section.put(k, org.json.JSONArray(v.toList()))
                                        else section.put(k, v)
                                    }
                                    root.put(name, section)
                                }
                                root.put("backup_version", 1)
                                val backupDir = requireNotNull(context.getExternalFilesDir(null)) {
                                    "App-specific storage unavailable"
                                }
                                val file = java.io.File(backupDir, "MyLaddoo_backup.json")
                                val encryptedBackup = backupStore.encrypt(
                                    root.toString(2),
                                    "my_laddoo_local_backup"
                                )
                                file.writeText(encryptedBackup)
                                Toast.makeText(context, "Backup saved: ${file.name} ✅", Toast.LENGTH_LONG).show()
                            }.onFailure {
                                Toast.makeText(context, "Backup failed: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NovaEmerald, contentColor = Color(0xFF041118)),
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Local Snapshot", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val backupDir = requireNotNull(context.getExternalFilesDir(null)) {
                                    "App-specific storage unavailable"
                                }
                                val file = java.io.File(backupDir, "MyLaddoo_backup.json")
                                if (!file.exists()) {
                                    Toast.makeText(context, "Koi backup file nahi mili!", Toast.LENGTH_SHORT).show()
                                    return@runCatching
                                }
                                val backupContent = backupStore.decrypt(
                                    file.readText(),
                                    "my_laddoo_local_backup"
                                )
                                require(backupContent.isNotBlank()) { "Backup decrypt nahi ho saka." }
                                val root = org.json.JSONObject(backupContent)
                                val backupVersion = root.optInt("backup_version", 1)
                                require(backupVersion == 1) { "Unsupported backup version: $backupVersion" }
                                val allowedSections = setOf(
                                    "laddoo_exam_prefs",
                                    "laddoo_health_prefs",
                                    "laddoo_expense_prefs",
                                    "laddoo_diary_prefs"
                                )
                                val sectionNames = root.keys().asSequence()
                                    .filter { it != "backup_version" }
                                    .toList()
                                require(sectionNames.all { it in allowedSections }) {
                                    "Backup contains an unsupported data section."
                                }
                                sectionNames.forEach { name ->
                                    val section = root.getJSONObject(name)
                                    val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
                                    val sk = section.keys()
                                    while (sk.hasNext()) {
                                        val k = sk.next()
                                        when (val v = section.get(k)) {
                                            is Boolean -> editor.putBoolean(k, v)
                                            is Int -> editor.putInt(k, v)
                                            is Long -> editor.putLong(k, v)
                                            is String -> editor.putString(k, v)
                                            is org.json.JSONArray -> {
                                                val set = mutableSetOf<String>()
                                                for (i in 0 until v.length()) set.add(v.getString(i))
                                                editor.putStringSet(k, set)
                                            }
                                        }
                                    }
                                    editor.apply()
                                }
                                Toast.makeText(context, "Data Restored! App restart karo ✅", Toast.LENGTH_LONG).show()
                            }.onFailure {
                                Toast.makeText(context, "Restore failed: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Restore Snapshot", color = NovaCyan) }
                }
            }

            SectionCard(title = "App Theme & Updates (v5.0)") {
                Text("Apna vibe / theme chuno:", color = NovaTextSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LaddooThemeId.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { t ->
                                val selected = t == currentTheme
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) t.swatch.copy(alpha = 0.22f) else NovaSurfaceHigh)
                                        .border(1.dp, if (selected) t.swatch else NovaBorder, RoundedCornerShape(12.dp))
                                        .clickable { onThemeChange(t) }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    androidx.compose.foundation.layout.Box(
                                        modifier = Modifier
                                            .height(14.dp)
                                            .width(14.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(t.swatch)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(t.label, color = NovaTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onCheckUpdates,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Check for Updates (v5.0.0 • GitHub)", color = NovaCyan, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(NovaSurface)
            .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Text(title, color = NovaCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        content()
    }
}
