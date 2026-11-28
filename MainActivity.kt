package com.focusstudy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Ink = Color(0xFF17212F)
private val Muted = Color(0xFF738091)
private val Blue = Color(0xFF315EFB)
private val Pale = Color(0xFFF3F5F8)
private val Green = Color(0xFF15966A)

data class StudySession(val subject: String, val minutes: Int, val date: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("focus_data", MODE_PRIVATE)
        setContent { FocusApp(prefs) }
    }
}

@Composable
fun FocusApp(prefs: android.content.SharedPreferences) {
    val subjects = remember { mutableStateListOf("Polity", "History", "Geography", "Economy", "Environment", "Current Affairs", "Ethics") }
    var selectedSubject by remember { mutableStateOf(subjects.first()) }
    var tab by remember { mutableStateOf("Focus") }
    var target by remember { mutableIntStateOf(prefs.getInt("target", 8)) }
    var focusMinutes by remember { mutableIntStateOf(prefs.getInt("focus", 25)) }
    var breakMinutes by remember { mutableIntStateOf(prefs.getInt("break", 5)) }
    var remaining by remember { mutableIntStateOf(focusMinutes * 60) }
    var running by remember { mutableStateOf(false) }
    var isBreak by remember { mutableStateOf(false) }
    var stopwatch by remember { mutableStateOf(false) }
    var watchSeconds by remember { mutableIntStateOf(0) }
    var breakReminder by remember { mutableStateOf(prefs.getBoolean("reminders", true)) }
    var history = remember {
        mutableStateListOf<StudySession>().apply {
            val raw = prefs.getString("history", "[]") ?: "[]"
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(StudySession(o.getString("subject"), o.getInt("minutes"), o.getString("date")))
                }
            } catch (_: Exception) {}
        }
    }
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    val todayMinutes = history.filter { it.date == today }.sumOf { it.minutes }
    val totalMinutes = history.sumOf { it.minutes }
    val subjectTotals = subjects.associateWith { s -> history.filter { it.subject == s }.sumOf { it.minutes } }

    fun saveHistory() {
        val arr = JSONArray()
        history.forEach {
            arr.put(JSONObject().put("subject", it.subject).put("minutes", it.minutes).put("date", it.date))
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }
    fun recordSession(minutes: Int) {
        if (minutes > 0) {
            history.add(0, StudySession(selectedSubject, minutes, today))
            saveHistory()
        }
    }

    LaunchedEffect(running, stopwatch) {
        while (running) {
            delay(1000)
            if (stopwatch) watchSeconds++
            else if (remaining > 0) remaining--
            else {
                running = false
                if (!isBreak) {
                    recordSession(focusMinutes)
                    isBreak = true
                    remaining = breakMinutes * 60
                } else {
                    isBreak = false
                    remaining = focusMinutes * 60
                }
            }
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Blue, background = Pale, surface = Color.White)) {
        Scaffold(
            containerColor = Pale,
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    listOf("Focus", "Subjects", "Reports", "Rank").forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = { tab = item },
                            icon = { Text(when(item) { "Focus" -> "◷"; "Subjects" -> "▤"; "Reports" -> "▥"; else -> "♛" }, fontSize = 18.sp) },
                            label = { Text(item) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("FOCUS", color = Blue, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("Study Companion", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.size(42.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                        Text("🎯", fontSize = 21.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
                when (tab) {
                    "Focus" -> FocusScreen(
                        selectedSubject, subjects, { selectedSubject = it }, focusMinutes, { focusMinutes = it; remaining = it * 60; prefs.edit().putInt("focus", it).apply() },
                        breakMinutes, { breakMinutes = it; prefs.edit().putInt("break", it).apply() },
                        remaining, running, { running = it }, isBreak, { isBreak = false; remaining = focusMinutes * 60; running = false },
                        stopwatch, { stopwatch = it; running = false; watchSeconds = 0 }, watchSeconds,
                        todayMinutes, target, { target = it; prefs.edit().putInt("target", it).apply() },
                        breakReminder, { breakReminder = it; prefs.edit().putBoolean("reminders", it).apply() },
                        { recordSession(focusMinutes); running = false }
                    )
                    "Subjects" -> SubjectsScreen(subjects, subjectTotals)
                    "Reports" -> ReportsScreen(history, todayMinutes, totalMinutes, target)
                    else -> RankScreen(todayMinutes)
                }
            }
        }
    }
}

@Composable
fun FocusScreen(
    selected: String, subjects: List<String>, onSubject: (String)->Unit,
    focus: Int, onFocus: (Int)->Unit, breakM: Int, onBreak: (Int)->Unit,
    remaining: Int, running: Boolean, onRunning: (Boolean)->Unit, isBreak: Boolean, onReset: ()->Unit,
    stopwatch: Boolean, onStopwatch: (Boolean)->Unit, watchSeconds: Int,
    today: Int, target: Int, onTarget: (Int)->Unit, reminders: Boolean, onReminders: (Boolean)->Unit,
    onSave: ()->Unit
) {
    var showSettings by remember { mutableStateOf(false) }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Today's progress", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text("${today / 60}h ${today % 60}m / ${target}h", color = Muted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { (today.toFloat() / (target * 60)).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(8.dp), color = Green, trackColor = Color(0xFFE1E7ED))
        }
        item {
            Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (stopwatch) "STOPWATCH" else if (isBreak) "BREAK TIME" else "FOCUS SESSION", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        TextButton(onClick = { showSettings = true }) { Text("Settings") }
                    }
                    Text(if (stopwatch) "%02d:%02d:%02d".format(watchSeconds/3600, (watchSeconds/60)%60, watchSeconds%60) else "%02d:%02d".format(remaining/60, remaining%60), fontSize = 52.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text(if (stopwatch) "Track open-ended study time" else if (isBreak) "Rest your mind before the next session" else "One focused session at a time", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { onRunning(!running) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text(if (running) "Pause" else "Start") }
                        OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Reset") }
                    }
                    if (stopwatch) {
                        TextButton(onClick = onSave) { Text("Save focus session") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        TextButton(onClick = { onStopwatch(false) }) { Text("Pomodoro", color = if (!stopwatch) Blue else Muted) }
                        TextButton(onClick = { onStopwatch(true) }) { Text("Stopwatch", color = if (stopwatch) Blue else Muted) }
                    }
                }
            }
        }
        item {
            Text("Study subject", fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 17.sp)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                subjects.chunked(3).forEach { group ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        group.forEach { s ->
                            FilterChip(selected = selected == s, onClick = { onSubject(s) }, label = { Text(s, fontSize = 11.sp) })
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Daily target", fontWeight = FontWeight.SemiBold, color = Ink)
                    Text("$target hours per day", color = Muted, fontSize = 13.sp)
                    Slider(value = target.toFloat(), onValueChange = { onTarget(it.toInt().coerceAtLeast(1)) }, valueRange = 1f..16f, steps = 14)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Break reminders", modifier = Modifier.weight(1f), color = Ink)
                        Switch(checked = reminders, onCheckedChange = onReminders)
                    }
                    Text("Reminder preference is saved on this device.", color = Muted, fontSize = 11.sp)
                }
            }
        }
    }
    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Timer settings") },
            text = {
                Column {
                    Text("Focus duration: $focus minutes")
                    Slider(value = focus.toFloat(), onValueChange = { onFocus(it.toInt().coerceIn(5, 90)) }, valueRange = 5f..90f, steps = 16)
                    Text("Break duration: $breakM minutes")
                    Slider(value = breakM.toFloat(), onValueChange = { onBreak(it.toInt().coerceIn(1, 30)) }, valueRange = 1f..30f, steps = 28)
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Done") } }
        )
    }
}

@Composable
fun SubjectsScreen(subjects: List<String>, totals: Map<String, Int>) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Subject-wise study", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Ink); Text("Time recorded across your study sessions", color = Muted) }
        items(subjects) { s ->
            val mins = totals[s] ?: 0
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).background(Pale, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Text("📘") }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(s, color = Ink, fontWeight = FontWeight.SemiBold); Text("${mins/60}h ${mins%60}m studied", color = Muted, fontSize = 12.sp) }
                    Text("${mins}m", color = Blue, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ReportsScreen(history: List<StudySession>, today: Int, total: Int, target: Int) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Study reports", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text("Your personal study history", color = Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 12.dp)) {
                StatCard("Today", "${today/60}h ${today%60}m", Modifier.weight(1f))
                StatCard("All time", "${total/60}h ${total%60}m", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Daily target completion", fontWeight = FontWeight.SemiBold, color = Ink)
                    LinearProgressIndicator(progress = { (today.toFloat()/(target*60)).coerceIn(0f,1f) }, modifier = Modifier.fillMaxWidth().padding(top=12.dp).height(8.dp), color = Green)
                    Text("${((today.toFloat()/(target*60))*100).toInt().coerceAtMost(100)}% completed", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top=6.dp))
                }
            }
            Text("Recent sessions", fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.padding(top=8.dp))
        }
        if (history.isEmpty()) item { Text("No sessions yet. Start your first focus session!", color = Muted) }
        items(history.take(60)) { session ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text(session.subject, color = Ink, fontWeight = FontWeight.SemiBold); Text(session.date, color = Muted, fontSize = 11.sp) }
                    Text("${session.minutes} min", color = Blue, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun RankScreen(today: Int) {
    val sample = listOf("You" to today, "Aspirant 02" to 390, "Aspirant 03" to 325, "Aspirant 04" to 280, "Aspirant 05" to 245)
    val sorted = sample.sortedByDescending { it.second }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Study leaderboard", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text("Motivate yourself with daily study goals", color = Muted)
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF0FF)), shape = RoundedCornerShape(16.dp), modifier = Modifier.padding(top=8.dp)) {
                Text("Your study time is private on this device. Other aspirants below are sample entries, not live users.", color = Color(0xFF3452A4), fontSize = 12.sp, modifier = Modifier.padding(14.dp))
            }
        }
        items(sorted) { pair ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("#${sorted.indexOf(pair)+1}", color = Blue, fontWeight = FontWeight.Bold, modifier = Modifier.width(38.dp))
                    Text(pair.first, color = Ink, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Text("${pair.second/60}h ${pair.second%60}m", color = Muted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) { Text(label, color = Muted, fontSize = 12.sp); Text(value, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
    }
}
