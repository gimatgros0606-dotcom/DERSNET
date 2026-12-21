package com.dersnet.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

private const val PREFS_NAME = "dersnet_local_store"
private const val KEY_SESSIONS = "dersnet_aksam_bloklari_v1"
private const val KEY_QUICK_NOTE = "dersnet_hizli_not_v1"

private const val WORK_SECONDS = 25 * 60
private const val SHORT_BREAK_SECONDS = 5 * 60
private const val LONG_BREAK_SECONDS = 15 * 60

data class StudySession(
    val id: String,
    val subject: String,
    val time: String,
    val note: String,
    val done: Boolean
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DersNetTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0F172A)
                ) {
                    DersNetScreen()
                }
            }
        }
    }
}

@Composable
fun DersNetTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = Color(0xFF38BDF8),
        onPrimary = Color(0xFF082F49),
        background = Color(0xFF0F172A),
        surface = Color(0xFF1E293B),
        onSurface = Color(0xFFF8FAFC),
        surfaceVariant = Color(0xFF273549),
        onSurfaceVariant = Color(0xFF94A3B8),
        error = Color(0xFFEF4444)
    )
    MaterialTheme(colorScheme = colors, content = content)
}

@Composable
fun DersNetScreen() {
    val context = LocalContext.current
    var sessions by remember { mutableStateOf(loadSessions(context)) }
    var quickNote by remember { mutableStateOf(loadQuickNote(context)) }

    var subjectInput by remember { mutableStateOf("") }
    var timeInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }

    // Pomodoro durumları (tamamen yerel sayaç)
    var totalSeconds by remember { mutableIntStateOf(WORK_SECONDS) }
    var remainingSeconds by remember { mutableIntStateOf(WORK_SECONDS) }
    var isRunning by remember { mutableStateOf(false) }
    var modeLabel by remember { mutableStateOf("Odak (25 dk)") }
    var completedPomodoros by remember { mutableIntStateOf(0) }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            if (remainingSeconds == 0) {
                isRunning = false
                if (modeLabel.startsWith("Odak")) {
                    completedPomodoros += 1
                }
            }
        }
    }

    fun selectMode(label: String, seconds: Int) {
        isRunning = false
        modeLabel = label
        totalSeconds = seconds
        remainingSeconds = seconds
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Üst Başlık
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "DersNet",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF8FAFC)
                )
                Text(
                    text = "Çevrimdışı • Yerel Kayıt • İzin Yok",
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
            }
            if (selectedTab == 0 && sessions.any { it.done }) {
                TextButton(
                    onClick = {
                        sessions = sessions.filterNot { it.done }
                        saveSessions(context, sessions)
                    }
                ) {
                    Text("Bitenleri Sil", color = Color(0xFFEF4444), fontSize = 12.sp)
                }
            }
        }

        // Sekmeler: Akşam Programı / Hızlı Not / Pomodoro
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 0.dp,
            containerColor = Color(0xFF1E293B),
            contentColor = Color(0xFF38BDF8),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Akşam (${sessions.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Hızlı Not") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Pomodoro") }
            )
        }

        when (selectedTab) {
            0 -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = subjectInput,
                                onValueChange = { subjectInput = it },
                                label = { Text("Ders / Konu") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = timeInput,
                                onValueChange = { timeInput = it },
                                label = { Text("Saat") },
                                singleLine = true,
                                placeholder = { Text("20:00") },
                                modifier = Modifier.width(104.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it },
                            label = { Text("Kısa hedef veya not (isteğe bağlı)") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val subject = subjectInput.trim()
                                if (subject.isNotEmpty()) {
                                    val newItem = StudySession(
                                        id = System.currentTimeMillis().toString(),
                                        subject = subject,
                                        time = timeInput.trim(),
                                        note = noteInput.trim(),
                                        done = false
                                    )
                                    sessions = listOf(newItem) + sessions
                                    saveSessions(context, sessions)
                                    subjectInput = ""
                                    timeInput = ""
                                    noteInput = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Akşam Programına Ekle", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (sessions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Henüz akşam ders bloğu yok.\nYukarıdan ilk konunu ekleyebilirsin.",
                            color = Color(0xFF94A3B8),
                            fontSize = 14.sp
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(sessions, key = { it.id }) { item ->
                            SessionCard(
                                session = item,
                                onToggle = {
                                    sessions = sessions.map {
                                        if (it.id == item.id) it.copy(done = !it.done) else it
                                    }
                                    saveSessions(context, sessions)
                                },
                                onDelete = {
                                    sessions = sessions.filterNot { it.id == item.id }
                                    saveSessions(context, sessions)
                                }
                            )
                        }
                    }
                }
            }

            1 -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    ) {
                        OutlinedTextField(
                            value = quickNote,
                            onValueChange = {
                                quickNote = it
                                saveQuickNote(context, it)
                            },
                            label = { Text("Akşam çalışırken alınan notlar") },
                            placeholder = { Text("Formüller, özetler veya yarın hatırlanacak şeyler...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Otomatik olarak cihaza kaydedilir",
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8)
                            )
                            Text(
                                text = "${quickNote.length} karakter",
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }

            else -> {
                val mins = remainingSeconds / 60
                val secs = remainingSeconds % 60
                val timeFormatted = String.format("%02d:%02d", mins, secs)
                val progress = if (totalSeconds > 0) {
                    remainingSeconds.toFloat() / totalSeconds.toFloat()
                } else 0f

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = modeLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF38BDF8)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = timeFormatted,
                            fontSize = 52.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF8FAFC)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = Color(0xFF38BDF8),
                            trackColor = Color(0xFF273549)
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    if (remainingSeconds == 0) {
                                        remainingSeconds = totalSeconds
                                    }
                                    isRunning = !isRunning
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(if (isRunning) "Duraklat" else "Başlat")
                            }
                            OutlinedButton(
                                onClick = {
                                    isRunning = false
                                    remainingSeconds = totalSeconds
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Sıfırla")
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = modeLabel.startsWith("Odak"),
                                onClick = { selectMode("Odak (25 dk)", WORK_SECONDS) },
                                label = { Text("25 dk") }
                            )
                            FilterChip(
                                selected = modeLabel.startsWith("Kısa"),
                                onClick = { selectMode("Kısa Mola (5 dk)", SHORT_BREAK_SECONDS) },
                                label = { Text("5 dk") }
                            )
                            FilterChip(
                                selected = modeLabel.startsWith("Uzun"),
                                onClick = { selectMode("Uzun Mola (15 dk)", LONG_BREAK_SECONDS) },
                                label = { Text("15 dk") }
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Tamamlanan akşam odak turu: $completedPomodoros",
                            fontSize = 13.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SessionCard(
    session: StudySession,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (session.done) Color(0xFF172033) else Color(0xFF273549)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Checkbox(
                        checked = session.done,
                        onCheckedChange = { onToggle() }
                    )
                    Text(
                        text = session.subject,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (session.done) Color(0xFF94A3B8) else Color(0xFFF8FAFC),
                        textDecoration = if (session.done) TextDecoration.LineThrough else TextDecoration.None
                    )
                }
                if (session.time.isNotEmpty()) {
                    Surface(
                        color = Color(0x2438BDF8),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = session.time,
                            color = Color(0xFF38BDF8),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            if (session.note.isNotEmpty()) {
                Text(
                    text = session.note,
                    fontSize = 13.sp,
                    color = Color(0xFFCBD5E1),
                    modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 4.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDelete) {
                    Text("Sil", color = Color(0xFFEF4444), fontSize = 12.sp)
                }
            }
        }
    }
}

private fun loadSessions(context: Context): List<StudySession> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_SESSIONS, "[]") ?: "[]"
    val list = mutableListOf<StudySession>()
    return try {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                StudySession(
                    id = obj.optString("id"),
                    subject = obj.optString("subject"),
                    time = obj.optString("time"),
                    note = obj.optString("note"),
                    done = obj.optBoolean("done", false)
                )
            )
        }
        list
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveSessions(context: Context, sessions: List<StudySession>) {
    val arr = JSONArray()
    sessions.forEach { s ->
        val obj = JSONObject()
        obj.put("id", s.id)
        obj.put("subject", s.subject)
        obj.put("time", s.time)
        obj.put("note", s.note)
        obj.put("done", s.done)
        arr.put(obj)
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_SESSIONS, arr.toString())
        .apply()
}

private fun loadQuickNote(context: Context): String {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_QUICK_NOTE, "") ?: ""
}

private fun saveQuickNote(context: Context, text: String) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_QUICK_NOTE, text)
        .apply()
}
