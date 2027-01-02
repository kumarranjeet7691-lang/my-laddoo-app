package com.nova.aiassistant.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.nova.aiassistant.R
import com.nova.aiassistant.data.AiMode
import com.nova.aiassistant.data.AssistantStatus
import androidx.compose.ui.platform.LocalUriHandler
import com.nova.aiassistant.data.ChatMessage
import com.nova.aiassistant.data.MessageRole
import com.nova.aiassistant.ui.NovaUiState
import com.nova.aiassistant.ui.theme.NovaAmber
import com.nova.aiassistant.ui.theme.NovaBg
import com.nova.aiassistant.ui.theme.NovaBorder
import com.nova.aiassistant.ui.theme.NovaCyan
import com.nova.aiassistant.ui.theme.NovaEmerald
import com.nova.aiassistant.ui.theme.NovaRose
import com.nova.aiassistant.ui.theme.NovaSurface
import com.nova.aiassistant.ui.theme.NovaSurfaceHigh
import com.nova.aiassistant.ui.theme.NovaTextPrimary
import com.nova.aiassistant.ui.theme.NovaTextSecondary
import com.nova.aiassistant.ui.theme.NovaViolet
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Key
import com.nova.aiassistant.data.AiProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatScreen(
    state: NovaUiState,
    onInputChange: (String) -> Unit,
    onSend: (String) -> Unit,
    onMicClick: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onClearChat: () -> Unit,
    onOpenNotes: () -> Unit = {},
    onMorningBrief: () -> Unit = {},
    onCameraClick: () -> Unit = {},
    onPickPhotoClick: () -> Unit = {},
    onPickFileClick: () -> Unit = {},
    onRemoveAttachment: () -> Unit = {},
    onModeChange: (AiMode) -> Unit = {},
    onStopGeneration: () -> Unit = {},
    onRegenerate: () -> Unit = {},
    onDeleteMessage: (Long) -> Unit = {},
    onSwitchProvider: (AiProvider) -> Unit = {},
    hasKeyForProvider: (AiProvider) -> Boolean = { false },
    onOpenSettings: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    var showAttachMenu by remember { mutableStateOf(false) }
    var showModelMenu by remember { mutableStateOf(false) }

    LaunchedEffect(state.messages.size, state.isThinking) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NovaOrb(
                    active = state.isListening || state.isThinking || state.isSpeaking,
                    size = 38.dp
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "My Laddoo",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.3.sp
                    )
                    val dotColor = when (state.status) {
                        AssistantStatus.READY, AssistantStatus.READY_ONLINE -> NovaEmerald
                        AssistantStatus.LISTENING -> NovaCyan
                        AssistantStatus.THINKING -> NovaViolet
                        AssistantStatus.SPEAKING -> NovaCyan
                        AssistantStatus.OFFLINE -> NovaAmber
                    }
                    Box {
                        val activeLabel = when (state.settings.provider) {
                            AiProvider.GEMINI -> "Gemini"
                            AiProvider.GROQ -> "Groq • Llama 3.3"
                            AiProvider.OPENROUTER -> "OpenRouter Free"
                            AiProvider.DEEPSEEK -> "DeepSeek"
                            AiProvider.QWEN -> "Qwen"
                            AiProvider.OPENAI -> "OpenAI • GPT"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .clickable { showModelMenu = true }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = activeLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Switch AI Model",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showModelMenu,
                            onDismissRequest = { showModelMenu = false },
                            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                        ) {
                            AiProvider.entries.forEach { provider ->
                                val selected = state.settings.provider == provider
                                val hasKey = hasKeyForProvider(provider)
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = provider.displayName,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                                Text(
                                                    text = "${provider.defaultModel} • ${if (provider.isFreeTier) "FREE" else "BYOK"}",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontSize = 10.sp
                                                )
                                            }
                                            Text(
                                                text = if (hasKey) "Ready" else "Add Key",
                                                color = if (hasKey) NovaEmerald else NovaAmber,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    },
                                    onClick = {
                                        showModelMenu = false
                                        onSwitchProvider(provider)
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Manage API Keys →",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Key,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                onClick = {
                                    showModelMenu = false
                                    onOpenSettings()
                                }
                            )
                        }
                    }
                }
            }
            Row {
                IconButton(onClick = onMorningBrief) {
                    Icon(
                        Icons.Rounded.WbSunny,
                        contentDescription = "Morning Brief",
                        tint = NovaAmber
                    )
                }
                IconButton(onClick = onOpenNotes) {
                    Icon(
                        Icons.Rounded.NoteAlt,
                        contentDescription = "Notes",
                        tint = NovaCyan
                    )
                }
                if (state.isSpeaking) {
                    IconButton(onClick = onStopSpeaking) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop speaking", tint = NovaCyan)
                    }
                }
                if (state.messages.isNotEmpty()) {
                    IconButton(onClick = onClearChat) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear chat",
                            tint = NovaTextSecondary
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        )

        // AI Mode Selector Strip (Smart | Thinking | Web | Research)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                AiMode.entries.forEach { mode ->
                    val active = state.aiMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else Color.Transparent
                            )
                            .clickable { onModeChange(mode) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (mode) {
                                AiMode.DEEP_RESEARCH -> "Research"
                                AiMode.WEB_SEARCH -> "Web"
                                else -> mode.label
                            },
                            color = if (active) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Chat Body
        if (state.messages.isEmpty()) {
            EmptyChatWelcome(
                userName = state.settings.userName,
                onQuickPrompt = onSend,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onCopy = { clipboard.setText(AnnotatedString(msg.text)) },
                        onSpeak = { onSpeakMessage(msg.text) },
                        onDelete = { onDeleteMessage(msg.id) },
                        onRegenerate = if (!msg.role.value.equals("user", true)) onRegenerate else null,
                        onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } }
                    )
                }
                if (state.isThinking) {
                    item {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(NovaSurfaceHigh)
                                .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = NovaCyan,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("My Laddoo is thinking...", color = NovaTextSecondary, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Voice Listening Strip
        AnimatedVisibility(visible = state.isListening) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0C1E2E))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(NovaCyan)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = state.partialVoiceText.ifBlank { "Listening... speak now!" },
                    color = NovaCyan,
                    fontSize = 13.sp
                )
            }
        }

        // Pending Attachment Preview Chip (Photo or Document)
        AnimatedVisibility(visible = state.pendingAttachment != null) {
            state.pendingAttachment?.let { att ->
                val sizeLabel = when {
                    att.sizeBytes >= 1024 * 1024 -> String.format(Locale.getDefault(), "%.1f MB", att.sizeBytes / (1024f * 1024f))
                    att.sizeBytes >= 1024 -> "${att.sizeBytes / 1024} KB"
                    else -> "${att.sizeBytes} B"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NovaSurface)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(NovaSurfaceHigh)
                            .border(1.dp, NovaCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (att.isImage) Icons.Rounded.Image else Icons.Rounded.Description,
                            contentDescription = null,
                            tint = if (att.isImage) NovaViolet else NovaCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.widthIn(max = 220.dp)) {
                            Text(
                                text = att.name,
                                color = NovaTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = "${if (att.isImage) "Photo" else "Document"} • $sizeLabel",
                                color = NovaTextSecondary,
                                fontSize = 10.sp
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove attachment",
                            tint = NovaRose,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { onRemoveAttachment() }
                        )
                    }
                }
            }
        }

        // Input Composer (Floating Pill Bar)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val pulseScale by rememberInfiniteTransition(label = "mic").animateFloat(
                initialValue = 1f,
                targetValue = if (state.isListening) 1.15f else 1f,
                animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
                label = "micScale"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        1.dp,
                        if (state.isListening) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        RoundedCornerShape(28.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    IconButton(
                        onClick = { showAttachMenu = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AttachFile,
                            contentDescription = "Attach file or photo",
                            tint = if (state.pendingAttachment != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = showAttachMenu,
                        onDismissRequest = { showAttachMenu = false },
                        modifier = Modifier.background(NovaSurfaceHigh)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Take a photo", color = NovaTextPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = NovaViolet) },
                            onClick = {
                                showAttachMenu = false
                                onCameraClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Choose from gallery", color = NovaTextPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, tint = NovaCyan) },
                            onClick = {
                                showAttachMenu = false
                                onPickPhotoClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Attach file (PDF, TXT, CSV, JSON)", color = NovaTextPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null, tint = NovaEmerald) },
                            onClick = {
                                showAttachMenu = false
                                onPickFileClick()
                            }
                        )
                    }
                }

                TextField(
                    value = state.inputText,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            text = if (state.pendingAttachment != null) "Ask about file..." else "Ask anything...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.weight(1f),
                    maxLines = 4,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )

                IconButton(
                    onClick = onMicClick,
                    modifier = Modifier
                        .scale(pulseScale)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.isListening) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            else Color.Transparent
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Voice Input",
                        tint = if (state.isListening) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.width(4.dp))

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.isThinking) Brush.linearGradient(listOf(NovaRose, NovaRose))
                            else Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))
                        )
                        .clickable(enabled = state.isThinking || state.inputText.isNotBlank() || state.pendingAttachment != null) {
                            if (state.isThinking) onStopGeneration() else onSend(state.inputText)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isThinking) Icons.Rounded.Stop else Icons.Rounded.Send,
                        contentDescription = if (state.isThinking) "Stop" else "Send",
                        tint = if (state.isThinking) Color.White else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyChatWelcome(
    userName: String,
    onQuickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val suggestions = listOf(
        "Turn on flashlight",
        "Open YouTube",
        "Set alarm for 7 AM",
        "Add note: Go to the gym tomorrow",
        "Create a productivity plan for today",
        "Google search latest AI news"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        NovaOrb(active = true, size = 84.dp)
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (userName.isNotBlank()) "Hello, $userName!" else "Hello! I'm My Laddoo",
            color = NovaTextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Type or speak — ask questions, save notes, set alarms, toggle torch, or open apps.",
            color = NovaTextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(26.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { prompt ->
                Surface(
                    color = NovaSurfaceHigh,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .border(1.dp, NovaBorder, RoundedCornerShape(20.dp))
                        .clickable { onQuickPrompt(prompt) }
                ) {
                    Text(
                        text = prompt,
                        color = NovaCyan,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

/** Render common inline Markdown without adding a heavyweight parser dependency. */
private fun renderBasicMarkdown(source: String): AnnotatedString {
    val pattern = Regex("""(\*\*[^*\n]+\*\*|\*[^*\n]+\*)""")
    val builder = AnnotatedString.Builder()
    var cursor = 0

    pattern.findAll(source).forEach { match ->
        builder.append(source.substring(cursor, match.range.first))
        val token = match.value
        val rendered = if (token.startsWith("**")) {
            token.substring(2, token.length - 2)
        } else {
            token.substring(1, token.length - 1)
        }
        val start = builder.length
        builder.append(rendered)
        val style = if (token.startsWith("**")) {
            SpanStyle(fontWeight = FontWeight.Bold)
        } else {
            SpanStyle(fontStyle = FontStyle.Italic)
        }
        builder.addStyle(style, start, builder.length)
        cursor = match.range.last + 1
    }

    builder.append(source.substring(cursor))
    return builder.toAnnotatedString()
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onDelete: () -> Unit,
    onRegenerate: (() -> Unit)? = null,
    onOpenUrl: (String) -> Unit = {}
) {
    val isUser = message.role == MessageRole.USER
    val timeText = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(message.timestamp))

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .background(
                    if (isUser) Brush.linearGradient(listOf(Color(0xFF0E4A66), Color(0xFF322366)))
                    else Brush.linearGradient(listOf(NovaSurfaceHigh, NovaSurfaceHigh))
                )
                .border(
                    1.dp,
                    if (isUser) NovaCyan.copy(alpha = 0.4f) else NovaBorder,
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column {
                Text(
                    text = renderBasicMarkdown(message.text),
                    color = NovaTextPrimary,
                    fontSize = 15.sp,
                    lineHeight = 21.sp
                )
                if (message.actionBadge != null) {
                    Spacer(Modifier.height(8.dp))
                    val badge = message.actionBadge
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (badge.success) NovaEmerald.copy(alpha = 0.14f)
                                else NovaRose.copy(alpha = 0.14f)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (badge.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (badge.success) NovaEmerald else NovaRose,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${badge.label} • ${badge.detail}",
                            color = if (badge.success) NovaEmerald else NovaRose,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (!message.sourceUrl.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .clickable { onOpenUrl(message.sourceUrl) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = "Open source",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Source: ${message.sourceName ?: "Web Link"}",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Text(text = timeText, color = NovaTextSecondary, fontSize = 10.sp)
            if (!isUser) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = "Speak",
                    tint = NovaTextSecondary,
                    modifier = Modifier.size(15.dp).clickable { onSpeak() }
                )
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy",
                    tint = NovaTextSecondary,
                    modifier = Modifier.size(14.dp).clickable { onCopy() }
                )
                if (onRegenerate != null) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Regenerate",
                        tint = NovaTextSecondary,
                        modifier = Modifier.size(14.dp).clickable { onRegenerate() }
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete",
                tint = NovaTextSecondary.copy(alpha = 0.7f),
                modifier = Modifier.size(14.dp).clickable { onDelete() }
            )
        }
    }
}

@Composable
fun NovaOrb(active: Boolean, size: androidx.compose.ui.unit.Dp) {
    val scale by rememberInfiniteTransition(label = "orb").animateFloat(
        initialValue = 0.96f,
        targetValue = if (active) 1.05f else 0.98f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "orbScale"
    )
    Box(
        modifier = Modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(listOf(NovaCyan, NovaViolet)),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.laddoo_girl_icon),
            contentDescription = "My Laddoo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
        )
    }
}
