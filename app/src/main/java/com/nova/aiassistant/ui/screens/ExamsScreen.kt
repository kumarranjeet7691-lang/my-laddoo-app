package com.nova.aiassistant.ui.screens

import android.content.Context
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
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class QuizQuestion(
    val exam: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

private val motivationQuotes = listOf(
    "Aaj ka 1 ghanta tumhare sapno ki sarkari naukri ka ek step hai. Rukna mat!",
    "SSC ho ya UPSC — jeet uski hoti hai jo roz thoda-thoda consistent padhta hai.",
    "Jo log aaj aaram kar rahe hain, kal wo tumhara selection list mein naam dekhenge!",
    "Ek mock test roz, ek revision roz — selection pakka hai bas bharosa rakho.",
    "Thakan lage toh yaad rakhna: maa-baap ki muskaan sabse bada motivation hai.",
    "Hard work beats talent when talent doesn't revise! Aaj ka target poora karo.",
    "Chhoti-chhoti daily jeet hi bade rank banati hai. Shuru karo abhi!",
    "Officer banne ka rasta books aur discipline se hokar jaata hai. Lag jao!"
)

private val examList = listOf("SSC CGL", "UPSC CSE", "SSC CHSL", "RRB NTPC", "IBPS / SBI", "State PCS")

private val dailyChecklistItems = listOf(
    "Quant / Maths Practice (30 Qs)",
    "Reasoning Set (25 Qs)",
    "English Vocab + Grammar",
    "GS / Current Affairs (Daily News)",
    "1 Mock Test / PYQ Section",
    "Night Revision (Notes)"
)

private val quizBank = listOf(
    QuizQuestion(
        exam = "SSC / UPSC",
        question = "Bharat ke Samvidhan mein 'Fundamental Duties' kis Amendment se jodi gayi thi?",
        options = listOf("42nd Amendment", "44th Amendment", "52nd Amendment", "86th Amendment"),
        correctIndex = 0,
        explanation = "42nd Constitutional Amendment Act, 1976 ne Swaran Singh Committee ki sifarish par Article 51A joda."
    ),
    QuizQuestion(
        exam = "SSC CGL",
        question = "Reserve Bank of India (RBI) ki sthapna kis varsh hui thi?",
        options = listOf("1935", "1947", "1949", "1950"),
        correctIndex = 0,
        explanation = "RBI 1 April 1935 ko RBI Act 1934 ke tahat establish hua tha."
    ),
    QuizQuestion(
        exam = "UPSC / GS",
        question = "India ki sabse lambi nadi (length inside India) kaun si hai?",
        options = listOf("Yamuna", "Ganga", "Godavari", "Brahmaputra"),
        correctIndex = 1,
        explanation = "Ganga Bharat mein lagbhag 2,525 km lambi hai."
    ),
    QuizQuestion(
        exam = "SSC / Science",
        question = "Vitamin C ki kami se kaun si bimari hoti hai?",
        options = listOf("Rickets", "Scurvy", "Beriberi", "Night Blindness"),
        correctIndex = 1,
        explanation = "Vitamin C (Ascorbic acid) ki kami se Scurvy hoti hai."
    ),
    QuizQuestion(
        exam = "UPSC / Polity",
        question = "Rajya Sabha ka ex-officio Chairman kaun hota hai?",
        options = listOf("President", "Prime Minister", "Vice President", "Lok Sabha Speaker"),
        correctIndex = 2,
        explanation = "Article 64 ke mutabik Bharat ka Vice President Rajya Sabha ka Chairman hota hai."
    )
)

@Composable
fun ExamsScreen(
    onOpenInHub: (String) -> Unit,
    onAskChat: (String) -> Unit,
    onSpeakText: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("laddoo_exam_prefs", Context.MODE_PRIVATE) }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val dayOfYear = remember { Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }

    var quoteIndex by remember { mutableIntStateOf(dayOfYear % motivationQuotes.size) }
    var targetExam by remember { mutableStateOf(prefs.getString("target_exam", "SSC CGL") ?: "SSC CGL") }
    var streak by remember { mutableIntStateOf(prefs.getInt("streak", 0)) }
    var lastDoneDate by remember { mutableStateOf(prefs.getString("last_done_date", "") ?: "") }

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

    var quizIdx by remember { mutableIntStateOf(dayOfYear % quizBank.size) }
    var selectedOption by remember { mutableIntStateOf(-1) }
    val currentQuiz = quizBank[quizIdx]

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
                    Text("SSC CGL • UPSC • RRB • Banking", color = NovaTextSecondary, fontSize = 11.sp)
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
                            streak += 1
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
                    StudyActionButton("GK Tricks", Modifier.weight(1f)) {
                        onAskChat("$targetExam important static GK tricks batao")
                    }
                }
            }

            // Quick In-App Portals (NEVER opens external browser!)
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
                    "PIB News" to "https://pib.gov.in"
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
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Mini Daily Quiz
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
                    Text("Daily Quiz • ${currentQuiz.exam}", color = NovaCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Next →",
                        color = NovaViolet,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            quizIdx = (quizIdx + 1) % quizBank.size
                            selectedOption = -1
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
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
                            .clickable(enabled = selectedOption == -1) { selectedOption = idx }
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
