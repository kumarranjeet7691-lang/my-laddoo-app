package com.nova.aiassistant

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nova.aiassistant.notifications.DailyNewsReceiver
import com.nova.aiassistant.security.AppLockPinStore
import com.nova.aiassistant.notifications.HealthReminderReceiver
import com.nova.aiassistant.ui.MainViewModel
import com.nova.aiassistant.ui.screens.AiHubScreen
import com.nova.aiassistant.ui.screens.AppLockScreen
import com.nova.aiassistant.ui.screens.ChatScreen
import com.nova.aiassistant.ui.screens.ExamsScreen
import com.nova.aiassistant.ui.screens.HealthScreen
import com.nova.aiassistant.ui.screens.NotesScreen
import com.nova.aiassistant.ui.screens.SettingsScreen
import com.nova.aiassistant.ui.screens.SplashScreen
import com.nova.aiassistant.ui.theme.LaddooThemeId
import com.nova.aiassistant.ui.theme.NovaBg
import com.nova.aiassistant.ui.theme.NovaCyan
import com.nova.aiassistant.ui.theme.NovaSurface
import com.nova.aiassistant.ui.theme.NovaSurfaceHigh
import com.nova.aiassistant.ui.theme.NovaTextSecondary
import com.nova.aiassistant.ui.theme.NovaTheme

private data class NavTab(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    private var unlockedState: MutableState<Boolean>? = null

    override fun onStop() {
        super.onStop()
        val lockEnabled = getSharedPreferences("laddoo_lock_prefs", MODE_PRIVATE)
            .getBoolean("pin_enabled", false)
        if (lockEnabled && !isChangingConfigurations) {
            unlockedState?.value = false
        }
    }

    override fun onRetainCustomNonConfigurationInstance(): Any? =
        unlockedState?.value

    override fun onResume() {
        super.onResume()
        val lockEnabled = getSharedPreferences("laddoo_lock_prefs", MODE_PRIVATE)
            .getBoolean("pin_enabled", false)
        if (lockEnabled) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DailyNewsReceiver.ensureChannel(this)
        val examPrefs = getSharedPreferences("laddoo_exam_prefs", MODE_PRIVATE)
        if (examPrefs.getBoolean("daily_notif_enabled", true)) {
            DailyNewsReceiver.scheduleDailyReminder(this, 7, 0)
        }
        val healthPrefs = getSharedPreferences("laddoo_health_prefs", MODE_PRIVATE)
        if (healthPrefs.getBoolean("water_reminder_enabled", true)) {
            HealthReminderReceiver.scheduleWaterReminders(this)
        }
        if (healthPrefs.getBoolean("period_reminder_enabled", true)) {
            HealthReminderReceiver.schedulePeriodReminders(this)
        }

        // Unlock only with a verified 4-digit PIN from encrypted storage.
        val lockPrefs = getSharedPreferences("laddoo_lock_prefs", MODE_PRIVATE)
        val pinStore = AppLockPinStore(this)
        val savedPin = pinStore.loadPin()
        val lockEnabled = lockPrefs.getBoolean("pin_enabled", false) && savedPin.length == 4
        if (lockPrefs.getBoolean("pin_enabled", false) && !lockEnabled) {
            lockPrefs.edit().putBoolean("pin_enabled", false).apply()
        }

        setContent {
            val themePrefs = remember { getSharedPreferences("laddoo_theme_prefs", MODE_PRIVATE) }
            var currentTheme by remember {
                mutableStateOf(LaddooThemeId.fromId(themePrefs.getString("theme_id", LaddooThemeId.MIDNIGHT_CYAN.id)))
            }
            var showSplash by remember { mutableStateOf(true) }
            val retainedUnlockState = lastCustomNonConfigurationInstance as? Boolean
            val unlockedValue = remember {
                mutableStateOf(if (lockEnabled) retainedUnlockState == true else true)
            }
            unlockedState = unlockedValue
            var unlocked by unlockedValue

            NovaTheme(themeId = currentTheme) {
                when {
                    showSplash -> SplashScreen(onFinished = { showSplash = false })
                    !unlocked -> AppLockScreen(
                        verifyPin = { enteredPin -> pinStore.loadPin() == enteredPin },
                        onUnlocked = { unlocked = true }
                    )
                    else -> NovaMainScaffold(
                        currentTheme = currentTheme,
                        onThemeChange = { newTheme ->
                            currentTheme = newTheme
                            themePrefs.edit().putString("theme_id", newTheme.id).apply()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NovaMainScaffold(
    vm: MainViewModel = viewModel(),
    currentTheme: LaddooThemeId = LaddooThemeId.MIDNIGHT_CYAN,
    onThemeChange: (LaddooThemeId) -> Unit = {}
) {
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var hubRequestedUrl by remember { mutableStateOf<String?>(null) }

    val tabs = listOf(
        NavTab("Chat", Icons.Rounded.AutoAwesome),
        NavTab("AI Hub", Icons.Rounded.Hub),
        NavTab("Exams", Icons.Rounded.School),
        NavTab("Health", Icons.Rounded.Favorite),
        NavTab("Settings", Icons.Rounded.Settings)
    )

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.toggleVoiceInput()
        } else {
            Toast.makeText(context, "Voice input ke liye mic permission zaroori hai.", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            vm.solvePhotoDoubt(bitmap)
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraLauncher.launch(null)
        } else {
            Toast.makeText(context, "Photo doubt solver ke liye camera permission chahiye.", Toast.LENGTH_SHORT).show()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            vm.onAttachmentSelected(uri)
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.onAttachmentSelected(uri)
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            vm.clearToast()
        }
    }

    Scaffold(
        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 11.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                            selectedTextColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                            unselectedIconColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                            indicatorColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> ChatScreen(
                    state = state,
                    onInputChange = vm::updateInput,
                    onSend = { vm.sendMessage(it) },
                    onMicClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            vm.toggleVoiceInput()
                        } else {
                            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onSpeakMessage = vm::speakMessage,
                    onStopSpeaking = vm::stopSpeaking,
                    onClearChat = vm::clearChat,
                    onOpenNotes = { selectedTab = 5 },
                    onMorningBrief = vm::playMorningBrief,
                    onModeChange = vm::setAiMode,
                    onStopGeneration = vm::stopGeneration,
                    onRegenerate = vm::regenerateLastResponse,
                    onDeleteMessage = vm::deleteMessage,
                    onCameraClick = {
                        val hasCam = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasCam) cameraLauncher.launch(null)
                        else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onPickPhotoClick = {
                        galleryLauncher.launch("image/*")
                    },
                    onPickFileClick = {
                        fileLauncher.launch(arrayOf("application/pdf", "text/*", "application/json"))
                    },
                    onRemoveAttachment = vm::clearPendingAttachment,
                    onSwitchProvider = vm::switchProvider,
                    hasKeyForProvider = { provider -> vm.loadProviderApiKey(provider).isNotBlank() },
                    onOpenSettings = { selectedTab = 4 }
                )

                1 -> AiHubScreen(
                    requestedUrl = hubRequestedUrl,
                    onRequestedUrlConsumed = { hubRequestedUrl = null }
                )

                2 -> ExamsScreen(
                    onOpenInHub = { url ->
                        hubRequestedUrl = url
                        selectedTab = 1
                    },
                    onAskChat = { prompt ->
                        selectedTab = 0
                        vm.sendMessage(prompt)
                    },
                    onSpeakText = vm::speakMessage
                )

                3 -> HealthScreen(
                    onAskHealthChat = { prompt ->
                        selectedTab = 0
                        vm.sendMessage(prompt)
                    }
                )

                4 -> SettingsScreen(
                    settings = state.settings,
                    memories = state.memories,
                    testStatus = state.testStatus,
                    currentTheme = currentTheme,
                    onThemeChange = onThemeChange,
                    onCheckUpdates = {
                        hubRequestedUrl = "https://github.com/kumarranjeet7691-lang/my-laddoo-app/actions"
                        selectedTab = 1
                    },
                    onLoadProviderKey = vm::loadProviderApiKey,
                    onSaveSettings = vm::saveSettings,
                    onTestConnection = vm::testConnection,
                    onAddMemory = vm::addMemory,
                    onDeleteMemory = vm::deleteMemory
                )

                5 -> NotesScreen(
                    notes = state.notes,
                    onAddNote = vm::addNote,
                    onToggleDone = vm::toggleNote,
                    onDeleteNote = vm::deleteNote
                )
            }
        }
    }
}
