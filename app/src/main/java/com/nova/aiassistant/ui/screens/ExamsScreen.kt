package com.nova.aiassistant.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.aiassistant.ai.ExamQuestionFetcher
import com.nova.aiassistant.notifications.DailyNewsReceiver
import com.nova.aiassistant.study.StudyStreakCalculator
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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val motivationQuotes = listOf(
    "One focused hour today brings you one step closer to ASO in CSS. Stay consistent!",
    "SSC CGL rewards daily discipline — small steps every single day build top ranks.",
    "Revise yesterday's mistakes, solve today's mock, and improve by 1% every day.",
    "Consistency beats intensity. Complete your daily target before you call it a day.",
    "Your future self will thank you for the mock test you didn't skip today.",
    "Hard work beats talent when talent doesn't revise. Stay locked in!",
    "Every formula mastered and every idiom revised pushes your score higher.",
    "Focus, accuracy, and daily revision — that's the winning SSC CGL formula."
)

private val examList = listOf("SSC CGL", "UPSC CSE", "SSC CHSL", "RRB NTPC", "IBPS / SBI", "State PCS")

private val studyFlashcards = listOf(
    "Article 21" to "Protection of Life and Personal Liberty (includes Right to Privacy).",
    "Article 32" to "Right to Constitutional Remedies — called 'Heart & Soul' by Dr. B. R. Ambedkar.",
    "SI Unit of Force" to "Newton (N) = kg·m/s²",
    "Speed of Light" to "3 × 10⁸ m/s in a vacuum",
    "Idiom: Break the ice" to "To initiate conversation and ease tension in a social setting.",
    "Idiom: Burn the midnight oil" to "To study or work late into the night.",
    "a² − b²" to "(a + b)(a − b)",
    "Compound Interest" to "A = P(1 + r/100)ⁿ, CI = A − P",
    "Quit India Movement" to "Launched on 8 August 1942 with the call 'Do or Die'.",
    "Highest Peak in India" to "K2 / Godwin-Austen (8,611 m) • Kanchenjunga (8,586 m, highest peak administered by India)"
)

private val dailyChecklistItems = listOf(
    "Quant / Maths Practice (30 Qs)",
    "Reasoning Set (25 Qs)",
    "English Vocab + Grammar",
    "GS / Current Affairs (Daily Newspaper)",
    "1 Mock Test / PYQ Section",
    "Night Revision (Notes)"
)

private val dailyNewspapers = listOf(
    "The Hindu" to "https://www.thehindu.com",
    "Indian Express" to "https://indianexpress.com",
    "Dainik Jagran" to "https://www.jagran.com",
    "PIB News" to "https://pib.gov.in",
    "Times of India" to "https://timesofindia.indiatimes.com",
    "Hindustan Times" to "https://www.hindustantimes.com"
)

@Composable
fun ExamsScreen(
    onOpenInHub: (String) -> Unit,
    onAskChat: (String) -> Unit,
    onSpeakText: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("laddoo_exam_prefs", Context.MODE_PRIVATE) }
    val fetcher = remember { ExamQuestionFetcher(context) }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val dayOfYear = remember { Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }

    var quoteIndex by remember { mutableIntStateOf(dayOfYear % motivationQuotes.size) }
    var targetExam by remember { mutableStateOf(prefs.getString("target_exam", "SSC CGL") ?: "SSC CGL") }
    var streak by remember { mutableIntStateOf(prefs.getInt("streak", 0)) }
    var lastDoneDate by remember { mutableStateOf(prefs.getString("last_done_date", "") ?: "") }
    var dailyNotifEnabled by remember { mutableStateOf(prefs.getBoolean("daily_notif_enabled", true)) }
    var countdownDays by remember { mutableIntStateOf(prefs.getInt("exam_countdown_days", 90)) }
    var mockActive by remember { mutableStateOf(false) }
    var mockScore by remember { mutableIntStateOf(0) }
    var mockAnswered by remember { mutableIntStateOf(0) }
    var mockTimeLeft by remember { mutableIntStateOf(60) }
    var bestMockScore by remember { mutableIntStateOf(prefs.getInt("best_mock_score", 0)) }
    var pomoTotalMinutes by remember { mutableIntStateOf(25) }
    var pomoSecondsLeft by remember { mutableIntStateOf(25 * 60) }
    var pomoRunning by remember { mutableStateOf(false) }
    var studyMinutesToday by remember {
        mutableIntStateOf(
            if (prefs.getString("pomo_date", "") == todayKey) prefs.getInt("pomo_minutes_today", 0) else 0
        )
    }
    var cardIndex by remember { mutableIntStateOf(0) }
    var cardFlipped by remember { mutableStateOf(false) }
    var errorNotebook by remember {
        val raw = prefs.getString("error_notebook_lines", "") ?: ""
        mutableStateOf(raw.split("||").filter { it.isNotBlank() })
    }
    var revisionItems by remember {
        val raw = prefs.getString("smart_revision_lines", "") ?: ""
        mutableStateOf(raw.split("||").filter { it.isNotBlank() })
    }
    var revTopicInput by remember { mutableStateOf("") }
    var lastMockSummary by remember { mutableStateOf(prefs.getString("last_mock_summary", "") ?: "") }
    val typingPassage = "Consistent daily effort transforms ordinary preparation into extraordinary results toward SSC CGL 2027 Assistant Section Officer in Central Secretariat Service."
    var typingInput by remember { mutableStateOf("") }
    var typingStartMs by remember { mutableStateOf(0L) }
    var bestWpm by remember { mutableIntStateOf(prefs.getInt("best_wpm", 0)) }

    var checkedSet by remember {
        mutableStateOf(
            if (prefs.getString("checklist_date", "") == todayKey) {
                prefs.getStringSet("checklist_items", emptySet())?.toSet() ?: emptySet()
            } else {
                prefs.edit().putString("checklist_date", todayKey).putStringSet("checklist_items", emptySet()).apply()
                emptySet()
            }
        )
    }

    var quizList by remember { mutableStateOf(fetcher.loadAllQuestions()) }
    var lastUpdatedLabel by remember { mutableStateOf(fetcher.lastUpdatedDate()) }
    var isUpdatingQuiz by remember { mutableStateOf(false) }
    var quizIdx by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableIntStateOf(-1) }
    val currentQuiz = quizList.getOrNull(quizIdx) ?: quizList.first()

    // Automatically fetch fresh questions once a day when Exams tab opens
    LaunchedEffect(Unit) {
        if (fetcher.needsDailyRefresh()) {
            isUpdatingQuiz = true
            fetcher.fetchFreshQuestions().onSuccess { updated ->
                quizList = updated
                lastUpdatedLabel = fetcher.lastUpdatedDate()
            }
            isUpdatingQuiz = false
        }
    }

    LaunchedEffect(mockActive) {
        while (mockActive && mockTimeLeft > 0) {
            kotlinx.coroutines.delay(1000L)
            mockTimeLeft -= 1
            if (mockTimeLeft == 0) {
                mockActive = false
                if (mockScore > bestMockScore) {
                    bestMockScore = mockScore
                    prefs.edit().putInt("best_mock_score", bestMockScore).apply()
                }
                val accPct = if (mockAnswered > 0) ((mockScore.toFloat() / mockAnswered) * 100).toInt() else 0
                val reason = when {
                    mockAnswered == 0 -> "Koi question attempt nahi kiya — speed badhao!"
                    accPct >= 80 -> "Strong accuracy! Ab speed aur time management pe focus karo."
                    accPct >= 50 -> "Mixed accuracy — silly mistakes & Error Notebook revise karo."
                    else -> "Concept gap lag raha hai — basic lecture + 1-3-7 revision karo."
                }
                lastMockSummary = "Score: $mockScore/$mockAnswered ($accPct%) • $reason"
                prefs.edit().putString("last_mock_summary", lastMockSummary).apply()
                Toast.makeText(context, "Time Up! Score: $mockScore / $mockAnswered ($accPct%)", Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(pomoRunning) {
        while (pomoRunning && pomoSecondsLeft > 0) {
            kotlinx.coroutines.delay(1000L)
            pomoSecondsLeft -= 1
            if (pomoSecondsLeft == 0) {
                pomoRunning = false
                studyMinutesToday += pomoTotalMinutes
                prefs.edit()
                    .putString("pomo_date", todayKey)
                    .putInt("pomo_minutes_today", studyMinutesToday)
                    .apply()
                onSpeakText("Shabaash! $pomoTotalMinutes minute ka study session poora ho gaya. Ab thoda break le lo!")
                Toast.makeText(context, "$pomoTotalMinutes min session complete! ✅", Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBg)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NovaSurface)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.School, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Govt Exam Hub", color = NovaTextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Daily study • GK practice • Mock tests", color = NovaTextSecondary, fontSize = 11.sp)
                }
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(NovaAmber.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = NovaAmber, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("$streak Day", color = NovaAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Daily Motivation Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF0E3A54), Color(0xFF2B1C52))))
                    .border(1.dp, NovaCyan.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Daily Motivation", color = NovaCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row {
                        IconButton(
                            onClick = { onSpeakText(motivationQuotes[quoteIndex]) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Speak", tint = NovaCyan, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { quoteIndex = (quoteIndex + 1) % motivationQuotes.size },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Next quote", tint = NovaCyan, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "\"${motivationQuotes[quoteIndex]}\"",
                    color = NovaTextPrimary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(12.dp))
                val doneToday = lastDoneDate == todayKey
                Button(
                    onClick = {
                        if (!doneToday) {
                            streak = StudyStreakCalculator.nextStreak(streak, lastDoneDate, todayKey)
                            lastDoneDate = todayKey
                            prefs.edit()
                                .putInt("streak", streak)
                                .putString("last_done_date", todayKey)
                                .apply()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (doneToday) NovaEmerald else NovaCyan,
                        contentColor = Color(0xFF041118)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (doneToday) "Aaj ki Padhai Complete! ✅ ($streak Day Streak)" else "Aaj ki Padhai Complete Mark Karo",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            // Exam Countdown & Timed Mock Test Card
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(NovaSurface)
                        .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("$targetExam Countdown", color = NovaCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    Text("$countdownDays Days", color = NovaTextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(-1 to "-1", 7 to "+7", 30 to "+30").forEach { (d, lbl) ->
                            Text(
                                lbl,
                                color = NovaCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NovaSurfaceHigh)
                                    .clickable {
                                        countdownDays = (countdownDays + d).coerceIn(1, 730)
                                        prefs.edit().putInt("exam_countdown_days", countdownDays).apply()
                                    }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(NovaSurface)
                        .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("60s Mock Sprint", color = NovaViolet, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (mockActive) "${mockTimeLeft}s • $mockScore/$mockAnswered" else "Best: $bestMockScore",
                        color = if (mockActive) NovaAmber else NovaTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (mockActive) "Stop" else "Start Mock",
                        color = Color(0xFF041118),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (mockActive) NovaRose else NovaCyan)
                            .clickable {
                                if (mockActive) {
                                    mockActive = false
                                } else {
                                    mockScore = 0
                                    mockAnswered = 0
                                    mockTimeLeft = 60
                                    quizIdx = 0
                                    selectedOption = -1
                                    mockActive = true
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // Daily Newspaper Alert & Notifications Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = NovaAmber, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Daily Study Reminder (7:00 AM)", color = NovaTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Reminder only — newspaper links and practice questions open inside Exams", color = NovaTextSecondary, fontSize = 11.sp)
                        }
                    }
                    Switch(
                        checked = dailyNotifEnabled,
                        onCheckedChange = { enabled ->
                            dailyNotifEnabled = enabled
                            prefs.edit().putBoolean("daily_notif_enabled", enabled).apply()
                            if (enabled) {
                                DailyNewsReceiver.scheduleDailyReminder(context, 7, 0)
                                Toast.makeText(context, "Daily 7:00 AM notification ON!", Toast.LENGTH_SHORT).show()
                            } else {
                                DailyNewsReceiver.cancelDailyReminder(context)
                                Toast.makeText(context, "Daily notification OFF", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = NovaCyan)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { DailyNewsReceiver.showDailyNotification(context) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Test Notification Abhi Bhejo", color = NovaCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Daily Newspapers (opens inside My Laddoo's AI Hub!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Newspaper, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Newspaper & Current-Affairs Links", color = NovaCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dailyNewspapers.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { (label, url) ->
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NovaSurfaceHigh)
                                        .border(1.dp, NovaBorder, RoundedCornerShape(12.dp))
                                        .clickable { onOpenInHub(url) }
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, color = NovaTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Built-in practice questions + external General Knowledge trivia
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "GK & General Studies Practice (${quizIdx + 1}/${quizList.size})",
                            color = NovaCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${currentQuiz.exam} • $lastUpdatedLabel",
                            color = NovaTextSecondary,
                            fontSize = 11.sp
                        )
                        Text(
                            "Practice material only — official PYQ status is not verified.",
                            color = NovaTextSecondary,
                            fontSize = 9.sp
                        )
                    }
                    if (isUpdatingQuiz) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NovaCyan, strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = "Update ↻",
                            color = NovaEmerald,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(NovaEmerald.copy(alpha = 0.14f))
                                .clickable {
                                    scope.launch {
                                        isUpdatingQuiz = true
                                        fetcher.fetchFreshQuestions()
                                            .onSuccess { updated ->
                                                quizList = updated
                                                lastUpdatedLabel = fetcher.lastUpdatedDate()
                                                quizIdx = 0
                                                selectedOption = -1
                                                Toast.makeText(context, "Naye questions update ho gaye (${updated.size})!", Toast.LENGTH_SHORT).show()
                                            }
                                            .onFailure {
                                                Toast.makeText(context, "Internet check karo — built-in practice questions abhi bhi available hain.", Toast.LENGTH_SHORT).show()
                                            }
                                        isUpdatingQuiz = false
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(currentQuiz.question, color = NovaTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                currentQuiz.options.forEachIndexed { idx, opt ->
                    val isPicked = selectedOption == idx
                    val isRight = idx == currentQuiz.correctIndex
                    val bg = when {
                        selectedOption == -1 -> NovaSurfaceHigh
                        isRight -> NovaEmerald.copy(alpha = 0.2f)
                        isPicked -> NovaRose.copy(alpha = 0.2f)
                        else -> NovaSurfaceHigh
                    }
                    val borderCol = when {
                        selectedOption == -1 -> NovaBorder
                        isRight -> NovaEmerald
                        isPicked -> NovaRose
                        else -> NovaBorder
                    }
                    Text(
                        text = opt,
                        color = NovaTextPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .border(1.dp, borderCol, RoundedCornerShape(10.dp))
                            .clickable(enabled = selectedOption == -1) {
                                selectedOption = idx
                                if (mockActive) {
                                    mockAnswered += 1
                                    if (idx == currentQuiz.correctIndex) mockScore += 1
                                }
                                if (idx != currentQuiz.correctIndex) {
                                    val entry = "${currentQuiz.exam}: ${currentQuiz.question} → Ans: ${currentQuiz.options[currentQuiz.correctIndex]}"
                                    if (!errorNotebook.contains(entry)) {
                                        val next = (listOf(entry) + errorNotebook).take(40)
                                        errorNotebook = next
                                        prefs.edit().putString("error_notebook_lines", next.joinToString("||")).apply()
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
                if (selectedOption != -1) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (selectedOption == currentQuiz.correctIndex) "Sahi jawab! ${currentQuiz.explanation}"
                        else "Galat! ${currentQuiz.explanation}",
                        color = if (selectedOption == currentQuiz.correctIndex) NovaEmerald else NovaAmber,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "← Prev",
                        color = NovaTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            quizIdx = if (quizIdx > 0) quizIdx - 1 else quizList.lastIndex
                            selectedOption = -1
                        }.padding(4.dp)
                    )
                    Text(
                        text = "Next Question →",
                        color = NovaViolet,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            quizIdx = (quizIdx + 1) % quizList.size
                            selectedOption = -1
                        }.padding(4.dp)
                    )
                }
            }

            // Target Exam Selector
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Text("Target Exam Chuno", color = NovaCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    examList.forEach { exam ->
                        val active = exam == targetExam
                        Text(
                            text = exam,
                            color = if (active) Color(0xFF041118) else NovaTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) NovaCyan else NovaSurfaceHigh)
                                .clickable {
                                    targetExam = exam
                                    prefs.edit().putString("target_exam", exam).apply()
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StudyActionButton("Daily Plan", Modifier.weight(1f)) {
                        onAskChat("$targetExam crack karne ke liye aaj ka 6 ghante ka smart study plan banao")
                    }
                    StudyActionButton("Current Affairs", Modifier.weight(1f)) {
                        onAskChat("$targetExam latest current affairs India")
                    }
                    StudyActionButton("PYQ Tricks", Modifier.weight(1f)) {
                        onAskChat("$targetExam previous year GK important questions")
                    }
                }
            }

            // Official Exam Portals (App ke andar hi)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Text("Official Exam Portals (App ke andar hi)", color = NovaCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                val portals = listOf(
                    "SSC Official" to "https://ssc.gov.in",
                    "UPSC Official" to "https://upsc.gov.in",
                    "Sarkari Result" to "https://www.sarkariresult.com",
                    "Testbook" to "https://testbook.com"
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    portals.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { (label, url) ->
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NovaSurfaceHigh)
                                        .border(1.dp, NovaBorder, RoundedCornerShape(12.dp))
                                        .clickable { onOpenInHub(url) }
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, color = NovaTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Mock Analyser + Smart Revision (1, 3, 7 Day) + Auto Error Notebook
            if (lastMockSummary.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                        .border(1.dp, NovaAmber.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .padding(14.dp)
                ) {
                    Text("Mock Analyser (Latest)", color = NovaAmber, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(lastMockSummary, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Smart Revision (1 • 3 • 7 Day Rule)", color = androidx.compose.material3.MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Aaj jo topic padho add karo — 1, 3 aur 7 din baad revision dates ban jayengi!", color = NovaTextSecondary, fontSize = 10.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = revTopicInput,
                        onValueChange = { revTopicInput = it },
                        placeholder = { Text("e.g. Percentage / Article 21", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Add",
                        color = Color(0xFF041118),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.primary)
                            .clickable {
                                if (revTopicInput.isNotBlank()) {
                                    val fmt = SimpleDateFormat("d MMM", Locale.getDefault())
                                    val c1 = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
                                    val c3 = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 3) }
                                    val c7 = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 7) }
                                    val line = "${revTopicInput.trim()} → D1:${fmt.format(c1.time)} • D3:${fmt.format(c3.time)} • D7:${fmt.format(c7.time)}"
                                    val next = (listOf(line) + revisionItems).take(25)
                                    revisionItems = next
                                    prefs.edit().putString("smart_revision_lines", next.joinToString("||")).apply()
                                    revTopicInput = ""
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
                revisionItems.take(6).forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("↻ $item", color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text("✕", color = NovaRose, fontSize = 11.sp, modifier = Modifier.clickable {
                            val next = revisionItems - item
                            revisionItems = next
                            prefs.edit().putString("smart_revision_lines", next.joinToString("||")).apply()
                        })
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(1.dp, NovaRose.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Error Notebook (${errorNotebook.size})", color = NovaRose, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    if (errorNotebook.isNotEmpty()) {
                        Text("Clear", color = NovaTextSecondary, fontSize = 11.sp, modifier = Modifier.clickable {
                            errorNotebook = emptyList()
                            prefs.edit().putString("error_notebook_lines", "").apply()
                        })
                    }
                }
                if (errorNotebook.isEmpty()) {
                    Text("Quiz/Mock mein jo bhi galti hogi, wo apne aap yahan save ho jayegi!", color = NovaTextSecondary, fontSize = 11.sp)
                } else {
                    errorNotebook.take(8).forEach { err ->
                        Text("• $err", color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                    }
                }
            }

            // SSC CGL 2027 Subject-Wise Syllabus Tracker (tap to cycle status!)
            val sylStatuses = listOf("Not Started", "Learning", "Practicing", "Revision", "Completed", "Needs Improvement")
            val sylTopics = listOf(
                "Quant: Percentage, Ratio & Profit/Loss",
                "Quant: SI/CI, Time & Work, TSD",
                "Quant: Algebra, Geometry & Trig",
                "English: Grammar & Subject-Verb",
                "English: Vocab, Idioms & One-Word",
                "English: Cloze Test & PQRS",
                "Reasoning: Analogy, Series & Coding",
                "Reasoning: Syllogism & Non-Verbal",
                "GA: Polity, History & Geography",
                "GA: Economy, Science & Current Affairs",
                "Computer: Architecture, MS Office & Net"
            )
            var syllabusMap by remember {
                mutableStateOf(
                    sylTopics.associateWith { topic ->
                        prefs.getString("syl_$topic", "Not Started") ?: "Not Started"
                    }
                )
            }
            val sylDoneCount = syllabusMap.values.count { it == "Completed" }
            val sylPct = ((sylDoneCount.toFloat() / sylTopics.size) * 100).toInt()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "SSC CGL 2027 Syllabus ($sylDoneCount/${sylTopics.size} • $sylPct%)",
                        color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Tap to update", color = NovaTextSecondary, fontSize = 10.sp)
                }
                sylTopics.forEach { topic ->
                    val st = syllabusMap[topic] ?: "Not Started"
                    val stColor = when (st) {
                        "Completed" -> NovaEmerald
                        "Needs Improvement" -> NovaRose
                        "Revision", "Practicing" -> NovaAmber
                        "Learning" -> androidx.compose.material3.MaterialTheme.colorScheme.primary
                        else -> NovaTextSecondary
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                val nextIdx = (sylStatuses.indexOf(st) + 1) % sylStatuses.size
                                val nextSt = sylStatuses[nextIdx]
                                prefs.edit().putString("syl_$topic", nextSt).apply()
                                syllabusMap = syllabusMap + (topic to nextSt)
                            }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(topic, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(st, color = stColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Daily Study Checklist
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Text(
                    "Focus / Pomodoro Timer (Aaj: $studyMinutesToday min)",
                    color = NovaCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                val mm = pomoSecondsLeft / 60
                val ss = pomoSecondsLeft % 60
                Text(
                    String.format(Locale.getDefault(), "%02d:%02d", mm, ss),
                    color = NovaTextPrimary,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(5 to "5m Break", 25 to "25m Focus", 50 to "50m Deep").forEach { (mins, label) ->
                        val active = pomoTotalMinutes == mins
                        Text(
                            label,
                            color = if (active) Color(0xFF041118) else NovaTextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) NovaCyan else NovaSurfaceHigh)
                                .clickable {
                                    pomoRunning = false
                                    pomoTotalMinutes = mins
                                    pomoSecondsLeft = mins * 60
                                }
                                .padding(vertical = 7.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { pomoRunning = !pomoRunning },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (pomoRunning) NovaAmber else NovaEmerald,
                            contentColor = Color(0xFF041118)
                        ),
                        modifier = Modifier.weight(1f)
                    ) { Text(if (pomoRunning) "Pause" else "Start Timer", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = {
                            pomoRunning = false
                            pomoSecondsLeft = pomoTotalMinutes * 60
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Reset", color = NovaCyan) }
                }
            }

            // Revision Flashcards Card
            val currentCard = studyFlashcards[cardIndex]
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Revision Flashcards (${cardIndex + 1}/${studyFlashcards.size})", color = NovaCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Tap card to flip", color = NovaTextSecondary, fontSize = 11.sp)
                }
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (cardFlipped) Brush.linearGradient(listOf(Color(0xFF143D36), Color(0xFF16243D)))
                            else Brush.linearGradient(listOf(Color(0xFF192442), Color(0xFF2B1C52)))
                        )
                        .border(1.dp, if (cardFlipped) NovaEmerald else NovaViolet, RoundedCornerShape(14.dp))
                        .clickable { cardFlipped = !cardFlipped }
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        if (cardFlipped) "ANSWER" else "TOPIC / TERM",
                        color = if (cardFlipped) NovaEmerald else NovaViolet,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (cardFlipped) currentCard.second else currentCard.first,
                        color = NovaTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "← Prev",
                        color = NovaTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            cardIndex = if (cardIndex > 0) cardIndex - 1 else studyFlashcards.lastIndex
                            cardFlipped = false
                        }.padding(4.dp)
                    )
                    Text(
                        "Next Card →",
                        color = NovaCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            cardIndex = (cardIndex + 1) % studyFlashcards.size
                            cardFlipped = false
                        }.padding(4.dp)
                    )
                }
            }

            // DEST English Typing Practice (SSC CGL)
            val elapsedMins = if (typingStartMs > 0L) ((System.currentTimeMillis() - typingStartMs) / 60000.0).coerceAtLeast(0.05) else 0.0
            val wordCount = typingInput.trim().takeIf { it.isNotEmpty() }?.split(Regex("\\s+"))?.size ?: 0
            val liveWpm = if (elapsedMins > 0.0) (wordCount / elapsedMins).toInt() else 0
            var typeErrs = 0
            for (i in typingInput.indices) {
                if (i >= typingPassage.length || typingInput[i] != typingPassage[i]) typeErrs++
            }
            val liveAcc = if (typingInput.isNotEmpty()) (((typingInput.length - typeErrs).toFloat() / typingInput.length) * 100).toInt().coerceIn(0, 100) else 100
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("DEST Typing Practice (27+ WPM)", color = NovaCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Best: $bestWpm WPM", color = NovaEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    typingPassage,
                    color = NovaTextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(NovaSurfaceHigh)
                        .padding(10.dp)
                )
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = typingInput,
                    onValueChange = {
                        if (typingStartMs == 0L && it.isNotEmpty()) typingStartMs = System.currentTimeMillis()
                        typingInput = it
                    },
                    placeholder = { Text("Yahan type karna shuru karo...", fontSize = 12.sp) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("WPM: $liveWpm • Acc: $liveAcc% • Err: $typeErrs", color = NovaTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Save",
                        color = Color(0xFF041118),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(NovaCyan)
                            .clickable {
                                if (liveWpm > bestWpm) {
                                    bestWpm = liveWpm
                                    prefs.edit().putInt("best_wpm", bestWpm).apply()
                                }
                                Toast.makeText(context, "Saved $liveWpm WPM ($liveAcc% acc)", Toast.LENGTH_SHORT).show()
                                typingInput = ""
                                typingStartMs = 0L
                            }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // #11 Weakness Heatmap + #12 "Sirf 2 Ghante Hain" + #16 Formula Vault + #17 Daily 10 Vocab + #20 Weekly Report Card
            var twoHourPlan by remember { mutableStateOf("") }
            var showWeeklyReport by remember { mutableStateOf(false) }
            val vocabLearnedKey = "vocab_done_$todayKey"
            var vocabDoneSet by remember {
                mutableStateOf(prefs.getStringSet(vocabLearnedKey, emptySet())?.toSet() ?: emptySet())
            }
            val dailyVocab = listOf(
                "Ubiquitous" to "Har jagah maujood (Syn: Omnipresent)",
                "Ephemeral" to "Thodi der tikne wala (Syn: Transient)",
                "Meticulous" to "Bahut dhyan dene wala (Syn: Thorough)",
                "Pragmatic" to "Practical soch wala (Syn: Realistic)",
                "Resilient" to "Musibat ke baad ubharne wala (Syn: Tough)",
                "Candid" to "Saaf aur sach bolne wala (Syn: Frank)",
                "Diligent" to "Mehanti aur lagatar (Syn: Hardworking)",
                "Alleviate" to "Dard/pareshani kam karna (Syn: Relieve)",
                "Benevolent" to "Dayalu aur madadgar (Syn: Kind)",
                "Ambiguous" to "Jo clear na ho (Syn: Unclear)"
            )
            val formulaShortcuts = listOf(
                "Percentage Change" to "((New - Old) / Old) × 100",
                "Successive % (a, b)" to "a + b + (a×b)/100",
                "Profit %" to "(Profit / CP) × 100  |  SP = CP × (100+P)/100",
                "SI & CI (2 yrs)" to "SI = PRT/100  |  CI - SI = P(R/100)²",
                "Avg Speed (equal dist)" to "2xy / (x + y)",
                "Algebra" to "a² - b² = (a+b)(a-b) | (a+b)² = a²+b²+2ab",
                "Trig Basics" to "sin²θ + cos²θ = 1 | sec²θ - tan²θ = 1",
                "Cylinder Volume" to "πr²h  |  Cone = ⅓πr²h  |  Sphere = ⁴⁄₃πr³"
            )

            // #11 Weakness Heatmap Grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Weakness Heatmap", color = androidx.compose.material3.MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("🟢 Strong/Done  •  🟡 In Progress  •  🔴 Weak / Focus", color = NovaTextSecondary, fontSize = 10.sp)
                syllabusMap.entries.chunked(3).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { (topic, st) ->
                            val bg = when (st) {
                                "Completed" -> NovaEmerald.copy(alpha = 0.25f)
                                "Needs Improvement" -> NovaRose.copy(alpha = 0.30f)
                                "Learning", "Practicing", "Revision" -> NovaAmber.copy(alpha = 0.22f)
                                else -> NovaSurfaceHigh
                            }
                            val txt = when (st) {
                                "Completed" -> NovaEmerald
                                "Needs Improvement" -> NovaRose
                                "Learning", "Practicing", "Revision" -> NovaAmber
                                else -> NovaTextSecondary
                            }
                            Text(
                                topic.substringAfter(": ").take(12),
                                color = txt,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .padding(horizontal = 6.dp, vertical = 7.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }

            // #12 "Sirf 2 Ghante Hain" High-ROI Mode
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2B1C52), Color(0xFF171126))))
                    .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sirf 2 Ghante Hain? ⚡", color = androidx.compose.material3.MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Make Plan",
                        color = Color(0xFF041118),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.primary)
                            .clickable {
                                val weakTop = syllabusMap.entries.firstOrNull { it.value == "Needs Improvement" || it.value == "Not Started" }?.key ?: "Maths Practice Questions"
                                twoHourPlan = "⚡ 120-Min Emergency SSC Plan:\n• 45 min: $weakTop (focused practice questions)\n• 30 min: English Vocab + Cloze Test\n• 25 min: Reasoning Speed Set (25 Qs)\n• 20 min: Error Notebook + Daily Current Affairs"
                                onSpeakText("Sirf do ghante hain toh 45 minute weak topic PYQ, 30 minute English, 25 minute Reasoning aur 20 minute Error Notebook revise karo.")
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                if (twoHourPlan.isNotBlank()) {
                    Text(twoHourPlan, color = NovaTextPrimary, fontSize = 12.sp, lineHeight = 18.sp)
                } else {
                    Text("Kam time mein sabse best high-score SSC plan generate karo.", color = NovaTextSecondary, fontSize = 11.sp)
                }
            }

            // #16 Maths Formula & Shortcut Vault
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Maths Formula & Shortcut Vault", color = NovaAmber, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                formulaShortcuts.forEach { (name, formula) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(name, color = NovaAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(formula, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                    }
                }
            }

            // #17 Daily 10 Vocabulary Builder
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Daily 10 SSC Vocab (${vocabDoneSet.size}/10 Learned)", color = NovaEmerald, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                dailyVocab.forEach { (word, meaning) ->
                    val learned = word in vocabDoneSet
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (learned) NovaEmerald.copy(alpha = 0.14f) else androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                val next = if (learned) vocabDoneSet - word else vocabDoneSet + word
                                vocabDoneSet = next
                                prefs.edit().putStringSet(vocabLearnedKey, next).apply()
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(word, color = if (learned) NovaEmerald else androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(meaning, color = NovaTextSecondary, fontSize = 10.sp)
                        }
                        Text(if (learned) "✓" else "○", color = if (learned) NovaEmerald else NovaTextSecondary, fontSize = 14.sp)
                    }
                }
            }

            // #32 Personalised Weak-Topics Test + #33 Rank Predictor + #34 Cut-off Tracker
            var mockScore200 by remember { mutableStateOf(prefs.getString("mock_score_200", "135") ?: "135") }
            var targetCutoff by remember { mutableStateOf(prefs.getString("target_cutoff", "145") ?: "145") }
            val sNum = mockScore200.toIntOrNull()?.coerceIn(0, 200) ?: 0
            val cNum = targetCutoff.toIntOrNull()?.coerceIn(50, 200) ?: 145
            val gap = sNum - cNum
            val rankBand = when {
                sNum >= 170 -> "Est. Top 1% (ASO CSS Zone!)"
                sNum >= 155 -> "Est. Top 3–5% (Strong Tier-1)"
                sNum >= 140 -> "Est. Top 8–12% (Competitive)"
                sNum >= 120 -> "Est. Top 20–30% (Push +20 marks)"
                else -> "Foundation Stage (Focus concepts & Error Notebook)"
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Rank Predictor & Cut-off Tracker", color = androidx.compose.material3.MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Estimate only — actual rank/cut-off exam difficulty par depend karta hai.", color = NovaTextSecondary, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = mockScore200,
                        onValueChange = {
                            mockScore200 = it.filter { ch -> ch.isDigit() }.take(3)
                            prefs.edit().putString("mock_score_200", mockScore200).apply()
                        },
                        label = { Text("Mock /200", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = targetCutoff,
                        onValueChange = {
                            targetCutoff = it.filter { ch -> ch.isDigit() }.take(3)
                            prefs.edit().putString("target_cutoff", targetCutoff).apply()
                        },
                        label = { Text("Target Cut-off", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    if (gap >= 0) "✅ +$gap marks above target • $rankBand"
                    else "⚠ ${-gap} marks below target • $rankBand",
                    color = if (gap >= 0) NovaEmerald else NovaAmber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Button(
                    onClick = {
                        val weakList = syllabusMap.entries
                            .filter { it.value == "Needs Improvement" || it.value == "Not Started" }
                            .map { it.key }
                            .take(3)
                            .ifEmpty { listOf("Quantitative Aptitude Practice", "English Vocabulary") }
                        onAskChat("Create a 5-question MCQ practice test ONLY from my weak SSC CGL topics: ${weakList.joinToString(", ")}. Include answers and short explanations at the end.")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NovaViolet, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Start Personalised Weak-Topics Test", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            }

            // #23 English Speaking Practice + #25 Document Vault + #26 Form/Exam Alerts + #30 Motivation Mode
            var docName by remember { mutableStateOf("") }
            var docCat by remember { mutableStateOf("Admit Card") }
            var docList by remember {
                val raw = prefs.getString("doc_vault_lines", "") ?: ""
                mutableStateOf(raw.split("||").filter { it.isNotBlank() })
            }
            var alertTitle by remember { mutableStateOf("") }
            var alertDate by remember { mutableStateOf("") }
            var alertList by remember {
                val raw = prefs.getString("exam_alert_lines", "") ?: ""
                mutableStateOf(raw.split("||").filter { it.isNotBlank() })
            }

            // #23 English Speaking Practice & #30 Low-Mood Motivation Mode
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        onAskChat("Let's do English speaking practice! Ask me 1 simple interview or daily question, correct my grammar politely, and suggest a better natural sentence.")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        contentColor = Color(0xFF041118)
                    ),
                    modifier = Modifier.weight(1f)
                ) { Text("Speaking Practice", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                Button(
                    onClick = {
                        val hp = context.getSharedPreferences("laddoo_health_prefs", Context.MODE_PRIVATE)
                        val boost = "Rukna mat! Dekho tum already kitna aage aa chuke ho: " +
                            "$streak din ki streak, $sylDoneCount syllabus topics done, " +
                            "best typing $bestWpm WPM, aur aaj ${hp.getInt("steps_today", 0)} steps! " +
                            "Bas aaj ka ek chhota step aur lo — SSC CGL 2027 ASO CSS tumhara hai!"
                        onSpeakText(boost)
                        Toast.makeText(context, boost, Toast.LENGTH_LONG).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NovaViolet, contentColor = Color.White),
                    modifier = Modifier.weight(1f)
                ) { Text("Push Me 💪", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
            }

            // #25 Document Vault (Admit Card, ID, Certificates — PIN Protected)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Document Vault (${docList.size})", color = androidx.compose.material3.MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Admit Card, ID numbers, Roll No & Certificates safe (PIN-protected app).", color = NovaTextSecondary, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Admit Card", "ID Proof", "Certificate", "Roll No").forEach { c ->
                        val active = docCat == c
                        Text(
                            c,
                            color = if (active) Color(0xFF041118) else androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { docCat = c }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = docName,
                        onValueChange = { docName = it },
                        placeholder = { Text("e.g. SSC Roll No / Reg ID", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Save",
                        color = Color(0xFF041118),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.primary)
                            .clickable {
                                if (docName.isNotBlank()) {
                                    val next = listOf("$docCat: ${docName.trim()}") + docList
                                    docList = next
                                    prefs.edit().putString("doc_vault_lines", next.joinToString("||")).apply()
                                    docName = ""
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
                docList.forEach { d ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("📄 $d", color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text("✕", color = NovaRose, fontSize = 11.sp, modifier = Modifier.clickable {
                            val next = docList - d
                            docList = next
                            prefs.edit().putString("doc_vault_lines", next.joinToString("||")).apply()
                        })
                    }
                }
            }

            // #26 Form / Exam Alerts (Form Date, Admit Card, Result)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Form & Exam Alerts (${alertList.size})", color = NovaAmber, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = alertTitle,
                        onValueChange = { alertTitle = it },
                        placeholder = { Text("e.g. SSC CGL Form", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = alertDate,
                        onValueChange = { alertDate = it },
                        placeholder = { Text("Date", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    Text(
                        "+",
                        color = Color(0xFF041118),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(NovaAmber)
                            .clickable {
                                if (alertTitle.isNotBlank()) {
                                    val next = listOf("${alertTitle.trim()} • ${alertDate.trim().ifBlank { "TBD" }}") + alertList
                                    alertList = next
                                    prefs.edit().putString("exam_alert_lines", next.joinToString("||")).apply()
                                    alertTitle = ""; alertDate = ""
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
                alertList.forEach { a ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("🔔 $a", color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text("✕", color = NovaRose, fontSize = 11.sp, modifier = Modifier.clickable {
                            val next = alertList - a
                            alertList = next
                            prefs.edit().putString("exam_alert_lines", next.joinToString("||")).apply()
                        })
                    }
                }
            }

            // #20 Weekly Report Card (Real Saved Data)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sunday Weekly Report Card", color = androidx.compose.material3.MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (showWeeklyReport) "Hide" else "Generate",
                        color = Color(0xFF041118),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.primary)
                            .clickable { showWeeklyReport = !showWeeklyReport }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                if (showWeeklyReport) {
                    val hp = context.getSharedPreferences("laddoo_health_prefs", Context.MODE_PRIVATE)
                    Text(
                        "• Study Streak: $streak days\n" +
                            "• Study Focus Today: $studyMinutesToday min\n" +
                            "• Syllabus Completed: $sylDoneCount/${sylTopics.size} ($sylPct%)\n" +
                            "• Best Mock Sprint: $bestMockScore  |  Best Typing: $bestWpm WPM\n" +
                            "• Error Notebook Items: ${errorNotebook.size}\n" +
                            "• Today's Steps: ${hp.getInt("steps_today", 0)}  |  Water: ${hp.getInt("water_glasses", 0)}/8\n" +
                            "• Vocab Mastered Today: ${vocabDoneSet.size}/10",
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.sp,
                        lineHeight = 19.sp
                    )
                }
            }

            // Daily Study Checklist
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Text(
                    "Aaj ka Study Target (${checkedSet.size}/${dailyChecklistItems.size})",
                    color = NovaCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                dailyChecklistItems.forEach { task ->
                    val checked = task in checkedSet
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val next = if (checked) checkedSet - task else checkedSet + task
                                checkedSet = next
                                prefs.edit()
                                    .putString("checklist_date", todayKey)
                                    .putStringSet("checklist_items", next)
                                    .apply()
                            }
                            .padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (checked) NovaEmerald else NovaTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = task,
                            color = if (checked) NovaTextSecondary else NovaTextPrimary,
                            fontSize = 13.sp,
                            textDecoration = if (checked) TextDecoration.LineThrough else null
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StudyActionButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(NovaSurfaceHigh)
            .border(1.dp, NovaCyan.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = NovaCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
