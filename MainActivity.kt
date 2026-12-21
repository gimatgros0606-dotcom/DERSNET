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
import org.json.JSONArray
import org.json.JSONObject

private const val PREFS_NAME = "dersnet_local_store"
private const val KEY_SESSIONS = "dersnet_aksam_bloklari_v1"
private const val KEY_QUICK_NOTE = "dersnet_hizli_not_v1"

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DersNetScreen() {
    val context = LocalContext.current
    var sessions by remember { mutableStateOf(loadSessions(context)) }
    var quickNote by remember { mutableStateOf(loadQuickNote(context)) }

    var subjectInput by remember { mutableStateOf("") }
    var timeInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }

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

        // Sekmeler: Akşam Programı / Hızlı Not
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color(0xFF1E293B),
            contentColor = Color(0xFF38BDF8),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Akşam Programı (${sessions.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Hızlı Not") }
            )
        }

        if (selectedTab == 0) {
            // Yeni Ders Bloğu Ekleme Kartı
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

            // Ders Blokları Listesi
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
        } else {
            // Akşam Hızlı Not Sekmesi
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

// --- Yerel Depolama (SharedPreferences) ---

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
