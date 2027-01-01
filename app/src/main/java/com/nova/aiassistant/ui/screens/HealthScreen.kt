package com.nova.aiassistant.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.core.content.ContextCompat
import com.nova.aiassistant.health.StepSensorManager
import com.nova.aiassistant.notifications.HealthReminderReceiver
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import java.util.concurrent.TimeUnit

private val activityChecklist = listOf(
    "Morning Walk / Run (30 min)",
    "Yoga / Stretching (15 min)",
    "Workout / Exercise",
    "Healthy Home Food",
    "No Junk Food Today"
)

private val moodOptions = listOf("😊 Happy", "😌 Calm", "😴 Tired", "😣 Cramps", "😫 Stressed")

@Composable
fun HealthScreen(
    onAskHealthChat: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("laddoo_health_prefs", Context.MODE_PRIVATE) }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val dateFmt = remember { SimpleDateFormat("d MMM yyyy", Locale.getDefault()) }

    // Reset daily metrics when date changes
    if (prefs.getString("daily_date", "") != todayKey) {
        prefs.edit()
            .putString("daily_date", todayKey)
            .putInt("steps_today", 0)
            .putInt("steps_manual_bonus", 0)
            .putInt("water_glasses", 0)
            .putString("mood_today", "")
            .putStringSet("activity_done", emptySet())
            .apply()
    }

    var lastPeriodMillis by remember { mutableLongStateOf(prefs.getLong("last_period_ms", 0L)) }
    var cycleLength by remember { mutableIntStateOf(prefs.getInt("cycle_length", 28).coerceIn(21, 40)) }
    var stepsToday by remember { mutableIntStateOf(prefs.getInt("steps_today", 0)) }
    var waterGlasses by remember { mutableIntStateOf(prefs.getInt("water_glasses", 0)) }
    var sleepHours by remember { mutableIntStateOf(prefs.getInt("sleep_hours", 7)) }
    var moodToday by remember { mutableStateOf(prefs.getString("mood_today", "") ?: "") }
    var doneActivities by remember {
        mutableStateOf(prefs.getStringSet("activity_done", emptySet())?.toSet() ?: emptySet())
    }
    var waterReminderOn by remember { mutableStateOf(prefs.getBoolean("water_reminder_enabled", true)) }
    var periodReminderOn by remember { mutableStateOf(prefs.getBoolean("period_reminder_enabled", true)) }

    val stepSensorManager = remember {
        StepSensorManager(context) { updated -> stepsToday = updated }
    }
    val activityPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) stepSensorManager.start()
    }

    DisposableEffect(Unit) {
        if (stepSensorManager.isAvailable) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val ok = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED
                if (ok) stepSensorManager.start()
                else activityPermLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            } else {
                stepSensorManager.start()
            }
        }
        onDispose { stepSensorManager.stop() }
    }

    val stepGoal = 8000
    val calories = (stepsToday * 0.04).toInt()
    val distanceKm = String.format(Locale.getDefault(), "%.2f", stepsToday * 0.00075)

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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = NovaRose, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Health & Wellness", color = NovaTextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Period Tracker • Activity • Hydration • Sleep", color = NovaTextSecondary, fontSize = 11.sp)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Period & Cycle Tracker Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF3E1529), Color(0xFF1F1638))))
                    .border(1.dp, NovaRose.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Text("Period & Cycle Tracker", color = NovaRose, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))

                if (lastPeriodMillis == 0L) {
                    Text(
                        "Apne cycle track karne ke liye neeche button dabao jab period start ho.",
                        color = NovaTextSecondary,
                        fontSize = 13.sp
                    )
                } else {
                    val daysPassed = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - lastPeriodMillis).toInt().coerceAtLeast(0)
                    val cycleDay = (daysPassed % cycleLength) + 1
                    val daysLeft = (cycleLength - (daysPassed % cycleLength)).let { if (it == 0) cycleLength else it }
                    val nextCal = Calendar.getInstance().apply {
                        timeInMillis = lastPeriodMillis
                        add(Calendar.DAY_OF_YEAR, ((daysPassed / cycleLength) + 1) * cycleLength)
                    }
                    // Rough estimate only: ovulation is often approximated around
                    // 14 days before the next period, but real cycles vary.
                    val estimatedOvulationDay = (cycleLength - 14).coerceIn(7, cycleLength - 3)
                    val phase = when {
                        cycleDay in 1..5 -> "Period Phase (Est.)"
                        cycleDay in (estimatedOvulationDay - 1)..(estimatedOvulationDay + 1) -> "Ovulation Window (Est.)"
                        cycleDay < estimatedOvulationDay - 1 -> "Follicular Phase (Est.)"
                        else -> "Luteal Phase (Est.)"
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Day $cycleDay", color = NovaTextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Text(phase, color = NovaRose, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Next in $daysLeft days", color = NovaAmber, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Est. ${dateFmt.format(nextCal.time)}", color = NovaTextSecondary, fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Last logged: ${dateFmt.format(Date(lastPeriodMillis))} • Cycle: $cycleLength days (estimate only)",
                        color = NovaTextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        "Cycle and ovulation dates are rough estimates, not contraception or medical advice.",
                        color = NovaTextSecondary,
                        fontSize = 9.sp
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Cycle Length: $cycleLength days", color = NovaTextPrimary, fontSize = 12.sp)
                    Row {
                        IconButton(
                            onClick = {
                                if (cycleLength > 21) {
                                    cycleLength -= 1
                                    prefs.edit().putInt("cycle_length", cycleLength).apply()
                                }
                            },
                            modifier = Modifier.size(30.dp)
                        ) { Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = NovaRose) }
                        IconButton(
                            onClick = {
                                if (cycleLength < 40) {
                                    cycleLength += 1
                                    prefs.edit().putInt("cycle_length", cycleLength).apply()
                                }
                            },
                            modifier = Modifier.size(30.dp)
                        ) { Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = NovaRose) }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val now = System.currentTimeMillis()
                        lastPeriodMillis = now
                        prefs.edit().putLong("last_period_ms", now).apply()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NovaRose, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Log Period Start (Aaj)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            // Physical Activity & Steps Card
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DirectionsWalk, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Physical Activity", color = NovaCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("$calories kcal • $distanceKm km", color = NovaEmerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "$stepsToday / $stepGoal steps",
                    color = NovaTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (stepsToday.toFloat() / stepGoal).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = NovaCyan,
                    trackColor = NovaSurfaceHigh
                )
                Text(
                    "Live sensor count updates while the Health tab is open. Background step tracking is not enabled yet.",
                    color = NovaTextSecondary,
                    fontSize = 9.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(-500 to "-500", 500 to "+500", 1000 to "+1000").forEach { (delta, label) ->
                        Text(
                            text = label,
                            color = NovaTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(NovaSurfaceHigh)
                                .border(1.dp, NovaBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    val bonus = prefs.getInt("steps_manual_bonus", 0) + delta
                                    prefs.edit().putInt("steps_manual_bonus", bonus).apply()
                                    stepsToday = (stepsToday + delta).coerceAtLeast(0)
                                    prefs.edit().putInt("steps_today", stepsToday).apply()
                                }
                                .padding(vertical = 8.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            // Water & Sleep Row
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                // Water
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(NovaSurface)
                        .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(4.dp))
                    Text("$waterGlasses / 8", color = NovaTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Water Glasses", color = NovaTextSecondary, fontSize = 11.sp)
                    Spacer(Modifier.height(6.dp))
                    Row {
                        IconButton(
                            onClick = {
                                if (waterGlasses > 0) {
                                    waterGlasses -= 1
                                    prefs.edit().putInt("water_glasses", waterGlasses).apply()
                                }
                            },
                            modifier = Modifier.size(30.dp)
                        ) { Icon(Icons.Rounded.Remove, contentDescription = "Less", tint = NovaCyan) }
                        IconButton(
                            onClick = {
                                if (waterGlasses < 15) {
                                    waterGlasses += 1
                                    prefs.edit().putInt("water_glasses", waterGlasses).apply()
                                }
                            },
                            modifier = Modifier.size(30.dp)
                        ) { Icon(Icons.Rounded.Add, contentDescription = "More", tint = NovaCyan) }
                    }
                }

                // Sleep
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(NovaSurface)
                        .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = NovaViolet, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(4.dp))
                    Text("$sleepHours hrs", color = NovaTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Sleep Last Night", color = NovaTextSecondary, fontSize = 11.sp)
                    val sleepTip = when {
                        sleepHours < 6 -> "Kam neend — aaj 20 min power nap & jaldi so jao!"
                        sleepHours <= 8 -> "Perfect sleep! Dimag aaj sharp rahega."
                        else -> "Thoda extra rest — morning walk se energy boost karo."
                    }
                    Text(sleepTip, color = if (sleepHours < 6) NovaAmber else NovaEmerald, fontSize = 9.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Row {
                        IconButton(
                            onClick = {
                                if (sleepHours > 1) {
                                    sleepHours -= 1
                                    prefs.edit().putInt("sleep_hours", sleepHours).apply()
                                }
                            },
                            modifier = Modifier.size(30.dp)
                        ) { Icon(Icons.Rounded.Remove, contentDescription = "Less", tint = NovaViolet) }
                        IconButton(
                            onClick = {
                                if (sleepHours < 14) {
                                    sleepHours += 1
                                    prefs.edit().putInt("sleep_hours", sleepHours).apply()
                                }
                            },
                            modifier = Modifier.size(30.dp)
                        ) { Icon(Icons.Rounded.Add, contentDescription = "More", tint = NovaViolet) }
                    }
                }
            }

            // Daily Mood
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Text("Aaj kaisa feel ho raha hai?", color = NovaCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    moodOptions.forEach { mood ->
                        val active = mood == moodToday
                        Text(
                            text = mood,
                            color = if (active) Color(0xFF041118) else NovaTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) NovaCyan else NovaSurfaceHigh)
                                .clickable {
                                    moodToday = mood
                                    prefs.edit().putString("mood_today", mood).apply()
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Daily Activity Checklist
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Text(
                    "Daily Fitness Checklist (${doneActivities.size}/${activityChecklist.size})",
                    color = NovaCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                activityChecklist.forEach { task ->
                    val checked = task in doneActivities
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val next = if (checked) doneActivities - task else doneActivities + task
                                doneActivities = next
                                prefs.edit().putStringSet("activity_done", next).apply()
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
                Spacer(Modifier.height(10.dp))
                Text(
                    if (stepSensorManager.isAvailable) "Auto Step Sensor Active (phone walk track hoga!)"
                    else "Manual mode (is device mein hardware step sensor nahi mila)",
                    color = if (stepSensorManager.isAvailable) NovaEmerald else NovaTextSecondary,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { onAskHealthChat("Period cramps relief aur daily fitness tips batao Hindi mein") },
                    colors = ButtonDefaults.buttonColors(containerColor = NovaViolet, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ask My Laddoo Health Tips", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            // Smart Water & Period Alerts Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Smart Health Alerts", color = NovaCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Water Reminder (Har 2 Ghante)", color = NovaTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("Hydration alert notification", color = NovaTextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = waterReminderOn,
                        onCheckedChange = { enabled ->
                            waterReminderOn = enabled
                            prefs.edit().putBoolean("water_reminder_enabled", enabled).apply()
                            if (enabled) HealthReminderReceiver.scheduleWaterReminders(context)
                            else HealthReminderReceiver.cancelWaterReminders(context)
                            Toast.makeText(context, if (enabled) "Water reminders ON" else "Water reminders OFF", Toast.LENGTH_SHORT).show()
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = NovaCyan)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Period Alert (2 Din Pehle)", color = NovaTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("Private cycle alert before expected date", color = NovaTextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = periodReminderOn,
                        onCheckedChange = { enabled ->
                            periodReminderOn = enabled
                            prefs.edit().putBoolean("period_reminder_enabled", enabled).apply()
                            if (enabled) HealthReminderReceiver.schedulePeriodReminders(context)
                            else HealthReminderReceiver.cancelPeriodReminders(context)
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = NovaRose)
                    )
                }
                OutlinedButton(
                    onClick = { HealthReminderReceiver.checkAndNotifyPeriod(context, forceTest = true) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Test Cycle Alert Abhi Bhejo", color = NovaRose, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Skincare Barrier & Irritant Ingredient Scanner (Sensitive Skin)
            var skProdName by remember { mutableStateOf("") }
            var skIngredients by remember { mutableStateOf("") }
            var skScanResult by remember { mutableStateOf<String?>(null) }
            val amDoneKey = "sk_am_done_$todayKey"
            val pmDoneKey = "sk_pm_done_$todayKey"
            var amDone by remember { mutableStateOf(prefs.getBoolean(amDoneKey, false)) }
            var pmDone by remember { mutableStateOf(prefs.getBoolean(pmDoneKey, false)) }
            var bloodGroup by remember { mutableStateOf(prefs.getString("blood_group", "") ?: "") }
            var allergies by remember { mutableStateOf(prefs.getString("allergies", "") ?: "") }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Skincare Barrier & Irritant Scanner", color = NovaRose, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Sensitive skin priority: fragrance-free, gentle & patch test first.", color = NovaTextSecondary, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (amDone) "AM Routine ✅" else "AM Routine",
                        color = if (amDone) Color(0xFF041118) else NovaTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (amDone) NovaEmerald else NovaSurfaceHigh)
                            .clickable {
                                amDone = !amDone
                                prefs.edit().putBoolean(amDoneKey, amDone).apply()
                            }
                            .padding(vertical = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Text(
                        if (pmDone) "PM Routine ✅" else "PM Routine",
                        color = if (pmDone) Color(0xFF041118) else NovaTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (pmDone) NovaViolet else NovaSurfaceHigh)
                            .clickable {
                                pmDone = !pmDone
                                prefs.edit().putBoolean(pmDoneKey, pmDone).apply()
                            }
                            .padding(vertical = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
                androidx.compose.material3.OutlinedTextField(
                    value = skProdName,
                    onValueChange = { skProdName = it },
                    label = { Text("Product Name", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = skIngredients,
                    onValueChange = { skIngredients = it },
                    label = { Text("Paste Ingredients to Scan", fontSize = 12.sp) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val irritants = listOf("fragrance", "parfum", "alcohol denat", "sodium lauryl sulfate", "sls", "essential oil", "peppermint", "eucalyptus", "witch hazel")
                        val lower = skIngredients.lowercase(Locale.getDefault())
                        val found = irritants.filter { lower.contains(it) }
                        skScanResult = if (found.isNotEmpty()) {
                            "⚠ Flagged irritants: ${found.joinToString(", ")} (Patch test first!)"
                        } else {
                            "✓ No common irritant flags detected in ${skProdName.ifBlank { "product" }}."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NovaRose, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Scan Ingredients", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                if (!skScanResult.isNullOrBlank()) {
                    Text(skScanResult!!, color = if (skScanResult!!.startsWith("⚠")) NovaAmber else NovaEmerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Medical Profile Vault (Private)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Health Profile Vault (Private)", color = androidx.compose.material3.MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                androidx.compose.material3.OutlinedTextField(
                    value = bloodGroup,
                    onValueChange = { bloodGroup = it; prefs.edit().putString("blood_group", it).apply() },
                    label = { Text("Blood Group (e.g. O+)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it; prefs.edit().putString("allergies", it).apply() },
                    label = { Text("Allergies / Conditions", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // #38 Weekly Skin Photo Progress Log (Private app storage)
            var skinPhotoDates by remember {
                val raw = prefs.getString("skin_photo_dates", "") ?: ""
                mutableStateOf(raw.split("||").filter { it.isNotBlank() })
            }
            val skinCamLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.TakePicturePreview()
            ) { bmp ->
                if (bmp != null) {
                    runCatching {
                        val dir = java.io.File(context.filesDir, "skin_progress")
                        if (!dir.exists()) dir.mkdirs()
                        val fileName = "skin_${System.currentTimeMillis()}.jpg"
                        val outFile = java.io.File(dir, fileName)
                        java.io.FileOutputStream(outFile).use { fos ->
                            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, fos)
                        }
                        val entry = "$todayKey • $fileName"
                        val next = (listOf(entry) + skinPhotoDates).take(12)
                        skinPhotoDates = next
                        prefs.edit().putString("skin_photo_dates", next.joinToString("||")).apply()
                        Toast.makeText(context, "Weekly skin photo saved privately!", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .border(1.dp, NovaRose.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Weekly Skin Photo Progress (${skinPhotoDates.size})", color = NovaRose, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Photos sirf app ke private storage mein save hoti hain (gallery mein leak nahi!).", color = NovaTextSecondary, fontSize = 10.sp)
                Button(
                    onClick = { skinCamLauncher.launch(null) },
                    colors = ButtonDefaults.buttonColors(containerColor = NovaRose, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Capture Weekly Skin Check Photo", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                skinPhotoDates.take(5).forEach { entry ->
                    Text("📸 ${entry.substringBefore(" • ")} saved privately", color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                }
            }

            // Skin Diary & Medication Reminders (Persistent)
            var diaryCond by remember { mutableStateOf("Calm") }
            var diaryNote by remember { mutableStateOf("") }
            var diaryDry by remember { mutableStateOf(false) }
            var diaryRed by remember { mutableStateOf(false) }
            var diaryItch by remember { mutableStateOf(false) }
            var savedDiaryList by remember {
                val raw = prefs.getString("skin_diary_lines", "") ?: ""
                mutableStateOf(raw.split("||").filter { it.isNotBlank() })
            }
            var medInput by remember { mutableStateOf("") }
            var medList by remember {
                val raw = prefs.getString("med_lines", "") ?: ""
                mutableStateOf(raw.split("||").filter { it.isNotBlank() })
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
                Text("Skin Diary (${savedDiaryList.size})", color = NovaRose, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Calm", "Dry", "Sensitive", "Irritated").forEach { c ->
                        val active = diaryCond == c
                        Text(
                            c,
                            color = if (active) Color(0xFF041118) else androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) NovaRose else androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { diaryCond = c }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("Dry" to diaryDry, "Red" to diaryRed, "Itch" to diaryItch).forEach { (lbl, flag) ->
                        Text(
                            if (flag) "☑ $lbl" else "☐ $lbl",
                            color = if (flag) NovaAmber else NovaTextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.clickable {
                                when (lbl) {
                                    "Dry" -> diaryDry = !diaryDry
                                    "Red" -> diaryRed = !diaryRed
                                    else -> diaryItch = !diaryItch
                                }
                            }
                        )
                    }
                }
                androidx.compose.material3.OutlinedTextField(
                    value = diaryNote,
                    onValueChange = { diaryNote = it },
                    label = { Text("Reaction / Notes", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val tags = listOfNotNull(if (diaryDry) "Dry" else null, if (diaryRed) "Red" else null, if (diaryItch) "Itch" else null).joinToString(",")
                        val line = "$todayKey • $diaryCond${if (tags.isNotEmpty()) " [$tags]" else ""}${if (diaryNote.isNotBlank()) " — $diaryNote" else ""}"
                        val next = (listOf(line) + savedDiaryList).take(20)
                        savedDiaryList = next
                        prefs.edit().putString("skin_diary_lines", next.joinToString("||")).apply()
                        diaryNote = ""
                        diaryDry = false; diaryRed = false; diaryItch = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NovaRose, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Skin Diary Entry", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                savedDiaryList.take(4).forEach { entry ->
                    Text(entry, color = NovaTextSecondary, fontSize = 11.sp)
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
                Text("Medication List (${medList.size})", color = androidx.compose.material3.MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Saved notes only — no notification is scheduled. Follow your doctor's prescribed dosage.", color = NovaTextSecondary, fontSize = 10.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = medInput,
                        onValueChange = { medInput = it },
                        placeholder = { Text("e.g. Vitamin D • after breakfast", fontSize = 12.sp) },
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
                                if (medInput.isNotBlank()) {
                                    val next = listOf(medInput.trim()) + medList
                                    medList = next
                                    prefs.edit().putString("med_lines", next.joinToString("||")).apply()
                                    medInput = ""
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
                medList.forEach { med ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("💊 $med", color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                        Text(
                            "✕",
                            color = NovaRose,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                val next = medList - med
                                medList = next
                                prefs.edit().putString("med_lines", next.joinToString("||")).apply()
                            }
                        )
                    }
                }
            }

            // 7-Day Weekly Progress Chart
            var chartMetric by remember { mutableIntStateOf(0) } // 0=Steps, 1=Water, 2=Study
            val examPrefsChart = remember { context.getSharedPreferences("laddoo_exam_prefs", Context.MODE_PRIVATE) }
            val studyMinToday = remember { examPrefsChart.getInt("pomo_minutes_today", 0) }
            val dayLabels = remember {
                val fmt = SimpleDateFormat("EEE", Locale.getDefault())
                List(7) { offset ->
                    val c = Calendar.getInstance()
                    c.add(Calendar.DAY_OF_YEAR, -(6 - offset))
                    fmt.format(c.time).take(2)
                }
            }
            val barValues = remember(chartMetric, stepsToday, waterGlasses, studyMinToday) {
                val prefKey = when (chartMetric) {
                    0 -> "hist_steps_"
                    1 -> "hist_water_"
                    else -> "hist_study_"
                }
                val todayVal = when (chartMetric) {
                    0 -> stepsToday
                    1 -> waterGlasses
                    else -> studyMinToday
                }
                val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                prefs.edit()
                    .putInt("hist_steps_$todayKey", stepsToday)
                    .putInt("hist_water_$todayKey", waterGlasses)
                    .putInt("hist_study_$todayKey", studyMinToday)
                    .apply()
                List(7) { offset ->
                    if (offset == 6) todayVal
                    else {
                        val c = Calendar.getInstance()
                        c.add(Calendar.DAY_OF_YEAR, -(6 - offset))
                        prefs.getInt(prefKey + keyFmt.format(c.time), 0)
                    }
                }
            }
            val maxVal = (barValues.maxOrNull() ?: 1).coerceAtLeast(1)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(NovaSurface)
                    .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Text("7-Day Progress Chart", color = NovaCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Steps", 1 to "Water", 2 to "Study").forEach { (idx, lbl) ->
                        val active = chartMetric == idx
                        Text(
                            lbl,
                            color = if (active) Color(0xFF041118) else NovaTextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) NovaCyan else NovaSurfaceHigh)
                                .clickable { chartMetric = idx }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(100.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    barValues.forEachIndexed { idx, value ->
                        val fraction = (value.toFloat() / maxVal).coerceIn(0.06f, 1f)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$value", color = NovaTextSecondary, fontSize = 9.sp)
                            Spacer(Modifier.height(3.dp))
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height((70f * fraction).dp)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(
                                        when (chartMetric) {
                                            0 -> if (idx == 6) NovaCyan else NovaCyan.copy(alpha = 0.45f)
                                            1 -> if (idx == 6) NovaEmerald else NovaEmerald.copy(alpha = 0.45f)
                                            else -> if (idx == 6) NovaViolet else NovaViolet.copy(alpha = 0.45f)
                                        }
                                    )
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(dayLabels[idx], color = NovaTextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
