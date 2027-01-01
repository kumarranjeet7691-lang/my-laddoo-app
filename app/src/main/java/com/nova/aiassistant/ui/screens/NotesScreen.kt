package com.nova.aiassistant.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.aiassistant.data.NovaNote
import com.nova.aiassistant.ui.theme.NovaBg
import com.nova.aiassistant.ui.theme.NovaBorder
import com.nova.aiassistant.ui.theme.NovaCyan
import com.nova.aiassistant.ui.theme.NovaEmerald
import com.nova.aiassistant.ui.theme.NovaRose
import com.nova.aiassistant.ui.theme.NovaSurface
import com.nova.aiassistant.ui.theme.NovaSurfaceHigh
import com.nova.aiassistant.ui.theme.NovaTextPrimary
import com.nova.aiassistant.ui.theme.NovaTextSecondary
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ExpenseEntry(
    val id: Long,
    val title: String,
    val amount: Double,
    val dateKey: String
)

private data class DiaryEntry(
    val id: Long,
    val mood: String,
    val text: String,
    val dateKey: String
)

@Composable
fun NotesScreen(
    notes: List<NovaNote>,
    onAddNote: (String, String) -> Unit,
    onToggleDone: (NovaNote) -> Unit,
    onDeleteNote: (Long) -> Unit
) {
    val context = LocalContext.current
    val expPrefs = remember { context.getSharedPreferences("laddoo_expense_prefs", Context.MODE_PRIVATE) }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val monthPrefix = todayKey.take(7)

    fun loadExpenses(): List<ExpenseEntry> {
        val raw = expPrefs.getString("items", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ExpenseEntry(
                    id = o.optLong("id"),
                    title = o.optString("title"),
                    amount = o.optDouble("amount"),
                    dateKey = o.optString("dateKey")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveExpenses(list: List<ExpenseEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("amount", it.amount)
                put("dateKey", it.dateKey)
            })
        }
        expPrefs.edit().putString("items", arr.toString()).apply()
    }

    var activeSection by remember { mutableIntStateOf(0) } // 0 = Notes, 1 = Expenses, 2 = Diary
    var showNoteDialog by remember { mutableStateOf(false) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showDiaryDialog by remember { mutableStateOf(false) }
    var expenses by remember { mutableStateOf(loadExpenses()) }

    val diaryPrefs = remember { context.getSharedPreferences("laddoo_diary_prefs", Context.MODE_PRIVATE) }
    fun loadDiary(): List<DiaryEntry> {
        val raw = diaryPrefs.getString("entries", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                DiaryEntry(o.optLong("id"), o.optString("mood", "😊"), o.optString("text"), o.optString("dateKey"))
            }
        }.getOrDefault(emptyList())
    }
    fun saveDiary(list: List<DiaryEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("mood", it.mood)
                put("text", it.text)
                put("dateKey", it.dateKey)
            })
        }
        diaryPrefs.edit().putString("entries", arr.toString()).apply()
    }
    var diaryEntries by remember { mutableStateOf(loadDiary()) }

    val todayTotal = expenses.filter { it.dateKey == todayKey }.sumOf { it.amount }
    val monthTotal = expenses.filter { it.dateKey.startsWith(monthPrefix) }.sumOf { it.amount }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NovaSurface)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Text("Notes, Kharcha & Diary", color = NovaTextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0 to "Notes (${notes.size})",
                        1 to "Kharcha (₹${todayTotal.toInt()})",
                        2 to "Diary (${diaryEntries.size})"
                    ).forEach { (idx, label) ->
                        val active = activeSection == idx
                        Text(
                            text = label,
                            color = if (active) Color(0xFF041118) else NovaTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) NovaCyan else NovaSurfaceHigh)
                                .clickable { activeSection = idx }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            if (activeSection == 0) {
                if (notes.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NoteAlt,
                            contentDescription = null,
                            tint = NovaTextSecondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Abhi koi note nahi hai", color = NovaTextSecondary, fontSize = 15.sp)
                        Spacer(Modifier.height(4.dp))
                        Text("+ button dabao ya chat mein bolo", color = NovaTextSecondary.copy(alpha = 0.7f), fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(notes, key = { it.id }) { note ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(NovaSurfaceHigh)
                                    .border(1.dp, NovaBorder, RoundedCornerShape(16.dp))
                                    .clickable { onToggleDone(note) }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = if (note.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Toggle done",
                                    tint = if (note.isDone) NovaEmerald else NovaCyan,
                                    modifier = Modifier.padding(top = 2.dp).size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.title,
                                        color = if (note.isDone) NovaTextSecondary else NovaTextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (note.isDone) TextDecoration.LineThrough else null
                                    )
                                    if (note.content.isNotBlank() && note.content != note.title) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = note.content,
                                            color = NovaTextSecondary,
                                            fontSize = 13.sp,
                                            textDecoration = if (note.isDone) TextDecoration.LineThrough else null
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteNote(note.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = NovaRose)
                                }
                            }
                        }
                    }
                }
            } else if (activeSection == 1) {
                // Expense Summary + List
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(NovaSurfaceHigh)
                            .border(1.dp, NovaBorder, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text("Aaj ka Kharcha", color = NovaTextSecondary, fontSize = 11.sp)
                        Text("₹${todayTotal.toInt()}", color = NovaCyan, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(NovaSurfaceHigh)
                            .border(1.dp, NovaBorder, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text("Is Mahine", color = NovaTextSecondary, fontSize = 11.sp)
                        Text("₹${monthTotal.toInt()}", color = NovaEmerald, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (expenses.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = NovaTextSecondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Abhi koi kharcha add nahi hua", color = NovaTextSecondary, fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(expenses.sortedByDescending { it.id }, key = { it.id }) { exp ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NovaSurfaceHigh)
                                    .border(1.dp, NovaBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exp.title, color = NovaTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    Text(exp.dateKey, color = NovaTextSecondary, fontSize = 11.sp)
                                }
                                Text("₹${exp.amount.toInt()}", color = NovaCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                IconButton(onClick = {
                                    val next = expenses.filterNot { it.id == exp.id }
                                    expenses = next
                                    saveExpenses(next)
                                }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = NovaRose)
                                }
                            }
                        }
                    }
                }
            } else {
                // Private Diary / Journal
                if (diaryEntries.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("📔", fontSize = 48.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Apni personal diary yahan likho (PIN locked!)", color = NovaTextSecondary, fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(diaryEntries.sortedByDescending { it.id }, key = { it.id }) { entry ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(NovaSurfaceHigh)
                                    .border(1.dp, NovaBorder, RoundedCornerShape(16.dp))
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${entry.mood}  ${entry.dateKey}", color = NovaCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    IconButton(
                                        onClick = {
                                            val next = diaryEntries.filterNot { it.id == entry.id }
                                            diaryEntries = next
                                            saveDiary(next)
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = NovaRose, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(entry.text, color = NovaTextPrimary, fontSize = 14.sp, lineHeight = 20.sp)
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                when (activeSection) {
                    0 -> showNoteDialog = true
                    1 -> showExpenseDialog = true
                    else -> showDiaryDialog = true
                }
            },
            containerColor = NovaCyan,
            contentColor = Color(0xFF041118),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add")
        }

        if (showNoteDialog) {
            var title by remember { mutableStateOf("") }
            var content by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showNoteDialog = false },
                containerColor = NovaSurface,
                title = { Text("Naya Note", color = NovaTextPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Details") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onAddNote(title, content)
                        showNoteDialog = false
                    }) { Text("Save", color = NovaCyan, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showNoteDialog = false }) { Text("Cancel", color = NovaTextSecondary) }
                }
            )
        }

        if (showExpenseDialog) {
            var title by remember { mutableStateOf("") }
            var amountStr by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showExpenseDialog = false },
                containerColor = NovaSurface,
                title = { Text("Kharcha Add Karo", color = NovaTextPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Kahan kharcha hua? (e.g. Chai / Book)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = amountStr, onValueChange = { amountStr = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Amount (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val amt = amountStr.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            val entry = ExpenseEntry(
                                id = System.currentTimeMillis(),
                                title = title.trim().ifBlank { "Kharcha" },
                                amount = amt,
                                dateKey = todayKey
                            )
                            val next = expenses + entry
                            expenses = next
                            saveExpenses(next)
                        }
                        showExpenseDialog = false
                    }) { Text("Add", color = NovaCyan, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showExpenseDialog = false }) { Text("Cancel", color = NovaTextSecondary) }
                }
            )
        }
        if (showDiaryDialog) {
            var mood by remember { mutableStateOf("😊") }
            var body by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showDiaryDialog = false },
                containerColor = NovaSurface,
                title = { Text("Aaj ki Diary", color = NovaTextPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("😊", "😌", "💪", "😴", "😔").forEach { em ->
                                Text(
                                    em,
                                    fontSize = 22.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (mood == em) NovaCyan.copy(alpha = 0.25f) else NovaSurfaceHigh)
                                        .clickable { mood = em }
                                        .padding(6.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("Aaj kya hua? Likh ya bol kar save karo...") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (body.isNotBlank()) {
                            val next = diaryEntries + DiaryEntry(System.currentTimeMillis(), mood, body.trim(), todayKey)
                            diaryEntries = next
                            saveDiary(next)
                        }
                        showDiaryDialog = false
                    }) { Text("Save", color = NovaCyan, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showDiaryDialog = false }) { Text("Cancel", color = NovaTextSecondary) }
                }
            )
        }
    }
}
