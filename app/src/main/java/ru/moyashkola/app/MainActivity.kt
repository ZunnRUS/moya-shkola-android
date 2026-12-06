package ru.moyashkola.app

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private const val PREFS = "moya_shkola"
private const val SCHOOL_URL = "https://myschool.edu.ru/"
private const val GOSUSLUGI_URL = "https://www.gosuslugi.ru/"
private val DAYS = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
private val RU = Locale("ru", "RU")

private data class Lesson(val id: Long, val day: String, val time: String, val subject: String, val room: String, val reminder: Boolean = false)
private data class Homework(val id: Long, val subject: String, val title: String, val due: String, val done: Boolean)
private data class StudyEvent(val id: Long, val date: String, val time: String, val title: String, val subject: String, val type: String, val reminder: Boolean)
private data class SubjectInfo(val id: Long, val name: String, val teacher: String)
private data class BackupData(
    val lessons: List<Lesson>, val homework: List<Homework>, val events: List<StudyEvent>,
    val subjects: List<SubjectInfo>, val notes: String, val dark: Boolean, val reminders: Boolean
)

private object LocalStore {
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun readLessons(context: Context): List<Lesson> = runCatching {
        val a = JSONArray(prefs(context).getString("lessons", "[]"))
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            Lesson(o.optLong("id"), o.optString("day"), o.optString("time"), o.optString("subject"), o.optString("room"), o.optBoolean("reminder"))
        }
    }.getOrDefault(emptyList())

    fun writeLessons(context: Context, list: List<Lesson>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("id", it.id).put("day", it.day).put("time", it.time).put("subject", it.subject).put("room", it.room).put("reminder", it.reminder)) }
        prefs(context).edit().putString("lessons", a.toString()).apply()
    }

    fun readHomework(context: Context): List<Homework> = runCatching {
        val a = JSONArray(prefs(context).getString("homework", "[]"))
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            Homework(o.optLong("id"), o.optString("subject"), o.optString("title"), o.optString("due"), o.optBoolean("done"))
        }
    }.getOrDefault(emptyList())

    fun writeHomework(context: Context, list: List<Homework>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("id", it.id).put("subject", it.subject).put("title", it.title).put("due", it.due).put("done", it.done)) }
        prefs(context).edit().putString("homework", a.toString()).apply()
    }

    fun readEvents(context: Context): List<StudyEvent> = runCatching {
        val a = JSONArray(prefs(context).getString("events", "[]"))
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            StudyEvent(o.optLong("id"), o.optString("date"), o.optString("time"), o.optString("title"), o.optString("subject"), o.optString("type"), o.optBoolean("reminder"))
        }
    }.getOrDefault(emptyList())

    fun writeEvents(context: Context, list: List<StudyEvent>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("id", it.id).put("date", it.date).put("time", it.time).put("title", it.title).put("subject", it.subject).put("type", it.type).put("reminder", it.reminder)) }
        prefs(context).edit().putString("events", a.toString()).apply()
    }

    fun readSubjects(context: Context): List<SubjectInfo> = runCatching {
        val a = JSONArray(prefs(context).getString("subjects", "[]"))
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            SubjectInfo(o.optLong("id"), o.optString("name"), o.optString("teacher"))
        }
    }.getOrDefault(emptyList())

    fun writeSubjects(context: Context, list: List<SubjectInfo>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("teacher", it.teacher)) }
        prefs(context).edit().putString("subjects", a.toString()).apply()
    }

    fun readNotes(context: Context) = prefs(context).getString("notes", "") ?: ""
    fun writeNotes(context: Context, value: String) = prefs(context).edit().putString("notes", value).apply()
    fun readDark(context: Context) = prefs(context).getBoolean("dark", false)
    fun writeDark(context: Context, value: Boolean) = prefs(context).edit().putBoolean("dark", value).apply()
    fun readReminders(context: Context) = prefs(context).getBoolean("reminders", false)
    fun writeReminders(context: Context, value: Boolean) = prefs(context).edit().putBoolean("reminders", value).apply()

    fun export(data: BackupData): String {
        val root = JSONObject().put("schemaVersion", 2).put("notes", data.notes).put("dark", data.dark).put("reminders", data.reminders)
        root.put("lessons", JSONArray().also { a -> data.lessons.forEach { a.put(JSONObject().put("id", it.id).put("day", it.day).put("time", it.time).put("subject", it.subject).put("room", it.room).put("reminder", it.reminder)) } })
        root.put("homework", JSONArray().also { a -> data.homework.forEach { a.put(JSONObject().put("id", it.id).put("subject", it.subject).put("title", it.title).put("due", it.due).put("done", it.done)) } })
        root.put("events", JSONArray().also { a -> data.events.forEach { a.put(JSONObject().put("id", it.id).put("date", it.date).put("time", it.time).put("title", it.title).put("subject", it.subject).put("type", it.type).put("reminder", it.reminder)) } })
        root.put("subjects", JSONArray().also { a -> data.subjects.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("teacher", it.teacher)) } })
        return root.toString(2)
    }

    fun parseBackup(raw: String): BackupData? = runCatching {
        val root = JSONObject(raw)
        require(root.optInt("schemaVersion") in 1..2)
        fun array(name: String) = root.optJSONArray(name) ?: JSONArray()
        val la = array("lessons")
        val lessons = (0 until la.length()).mapNotNull { i ->
            val o = la.optJSONObject(i) ?: return@mapNotNull null
            Lesson(o.optLong("id"), o.optString("day"), o.optString("time"), o.optString("subject"), o.optString("room"), o.optBoolean("reminder"))
        }
        val ha = array("homework")
        val homework = (0 until ha.length()).mapNotNull { i ->
            val o = ha.optJSONObject(i) ?: return@mapNotNull null
            Homework(o.optLong("id"), o.optString("subject"), o.optString("title"), o.optString("due"), o.optBoolean("done"))
        }
        val ea = array("events")
        val events = (0 until ea.length()).mapNotNull { i ->
            val o = ea.optJSONObject(i) ?: return@mapNotNull null
            StudyEvent(o.optLong("id"), o.optString("date"), o.optString("time"), o.optString("title"), o.optString("subject"), o.optString("type"), o.optBoolean("reminder"))
        }
        val sa = array("subjects")
        val subjects = (0 until sa.length()).mapNotNull { i ->
            val o = sa.optJSONObject(i) ?: return@mapNotNull null
            SubjectInfo(o.optLong("id"), o.optString("name"), o.optString("teacher"))
        }
        BackupData(lessons, homework, events, subjects, root.optString("notes"), root.optBoolean("dark"), root.optBoolean("reminders"))
    }.getOrNull()

    fun restore(context: Context, d: BackupData) {
        writeLessons(context, d.lessons); writeHomework(context, d.homework); writeEvents(context, d.events)
        writeSubjects(context, d.subjects); writeNotes(context, d.notes); writeDark(context, d.dark); writeReminders(context, d.reminders)
    }
}

private object ReminderScheduler {
    private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000

    fun syncAll(context: Context, lessons: List<Lesson>, events: List<StudyEvent>, enabled: Boolean) {
        lessons.forEach { cancel(context, it.id, "lesson") }
        events.forEach { cancel(context, it.id, "event") }
        if (!enabled || (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)) return
        lessons.filter { it.reminder }.forEach { scheduleWeekly(context, it) }
        events.filter { it.reminder }.forEach { scheduleEvent(context, it) }
    }

    private fun alarmIntent(context: Context, id: Long, type: String, title: String, body: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "ru.moyashkola.app.REMINDER." + type + "." + id
            putExtra("title", title); putExtra("body", body); putExtra("notificationId", id.toInt())
        }
        return PendingIntent.getBroadcast(context, (type + id.toString()).hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun cancel(context: Context, id: Long, type: String) {
        val intent = Intent(context, ReminderReceiver::class.java).apply { action = "ru.moyashkola.app.REMINDER." + type + "." + id }
        val pending = PendingIntent.getBroadcast(context, (type + id.toString()).hashCode(), intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (pending != null) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
            pending.cancel()
        }
    }

    private fun scheduleWeekly(context: Context, lesson: Lesson) {
        val dayIndex = DAYS.indexOf(lesson.day)
        val time = runCatching { LocalTime.parse(lesson.time) }.getOrNull() ?: return
        if (dayIndex < 0) return
        var date = LocalDate.now().with(TemporalAdjusters.nextOrSame(DayOfWeek.of(dayIndex + 1)))
        var trigger = date.atTime(time).minusMinutes(15).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (trigger <= System.currentTimeMillis()) {
            date = date.plusWeeks(1)
            trigger = date.atTime(time).minusMinutes(15).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
        val pending = alarmIntent(context, lesson.id, "lesson", "Скоро урок", lesson.subject + " начнётся через 15 минут")
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).setRepeating(AlarmManager.RTC_WAKEUP, trigger, WEEK_MS, pending)
    }

    private fun scheduleEvent(context: Context, event: StudyEvent) {
        val date = runCatching { LocalDate.parse(event.date) }.getOrNull() ?: return
        val time = runCatching { LocalTime.parse(event.time) }.getOrNull() ?: return
        val trigger = date.atTime(time).minusMinutes(15).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (trigger <= System.currentTimeMillis()) return
        val pending = alarmIntent(context, event.id, "event", "Скоро событие", event.title + " · " + event.subject)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MoyaShkolaApp() }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = "moya_shkola_reminders"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(channel, "Учебные напоминания", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, channel) else Notification.Builder(context)
        val n = builder.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(intent.getStringExtra("title") ?: "Моя школа")
            .setContentText(intent.getStringExtra("body") ?: "Скоро начнётся событие")
            .setAutoCancel(true).build()
        manager.notify(intent.getIntExtra("notificationId", 1), n)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        ReminderScheduler.syncAll(context, LocalStore.readLessons(context), LocalStore.readEvents(context), LocalStore.readReminders(context))
    }
}

@Composable
private fun MoyaShkolaApp() {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var dark by remember { mutableStateOf(LocalStore.readDark(context)) }
    var reminders by remember { mutableStateOf(LocalStore.readReminders(context)) }
    val lessons = remember { mutableStateListOf<Lesson>().apply { addAll(LocalStore.readLessons(context)) } }
    val homework = remember { mutableStateListOf<Homework>().apply { addAll(LocalStore.readHomework(context)) } }
    val events = remember { mutableStateListOf<StudyEvent>().apply { addAll(LocalStore.readEvents(context)) } }
    val subjects = remember { mutableStateListOf<SubjectInfo>().apply { addAll(LocalStore.readSubjects(context)) } }
    var notes by remember { mutableStateOf(LocalStore.readNotes(context)) }

    fun refreshAlarms() = ReminderScheduler.syncAll(context, lessons.toList(), events.toList(), reminders)
    LaunchedEffect(reminders, lessons.toList(), events.toList()) { refreshAlarms() }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            reminders = true
            LocalStore.writeReminders(context, true)
            refreshAlarms()
        } else Toast.makeText(context, "Разрешение на уведомления не выдано", Toast.LENGTH_LONG).show()
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            val snapshot = BackupData(lessons.toList(), homework.toList(), events.toList(), subjects.toList(), notes, dark, reminders)
            context.contentResolver.openOutputStream(uri)?.use { it.write(LocalStore.export(snapshot).toByteArray(Charsets.UTF_8)) }
                ?: error("Не удалось открыть файл")
        }.onSuccess { Toast.makeText(context, "Резервная копия сохранена", Toast.LENGTH_SHORT).show() }
            .onFailure { Toast.makeText(context, "Не удалось сохранить копию", Toast.LENGTH_LONG).show() }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Не удалось прочитать файл")
            val backup = LocalStore.parseBackup(raw) ?: error("Файл резервной копии повреждён")
            LocalStore.restore(context, backup)
            lessons.clear(); lessons.addAll(backup.lessons)
            homework.clear(); homework.addAll(backup.homework)
            events.clear(); events.addAll(backup.events)
            subjects.clear(); subjects.addAll(backup.subjects)
            notes = backup.notes; dark = backup.dark; reminders = backup.reminders
        }.onSuccess {
            refreshAlarms()
            Toast.makeText(context, "Резервная копия восстановлена", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Ошибка восстановления: " + it.message, Toast.LENGTH_LONG).show()
        }
    }

    fun toggleReminders() {
        if (reminders) {
            reminders = false
            LocalStore.writeReminders(context, false)
            refreshAlarms()
        } else if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else {
            reminders = true
            LocalStore.writeReminders(context, true)
            refreshAlarms()
        }
    }

    MaterialTheme(
        colorScheme = if (dark) darkColorScheme(
            primary = Color(0xFFA9B9FF), secondary = Color(0xFFBFC7E8),
            background = Color(0xFF10131C), surface = Color(0xFF191E2A)
        ) else lightColorScheme(
            primary = Color(0xFF3157D5), secondary = Color(0xFF56658E),
            background = Color(0xFFF5F7FC), surface = Color.White
        )
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar {
                    val tabs = listOf(
                        Triple("Главная", Icons.Filled.Home, 0),
                        Triple("Уроки", Icons.Filled.MenuBook, 1),
                        Triple("Задания", Icons.Filled.Assignment, 2),
                        Triple("Календарь", Icons.Filled.CalendarMonth, 3),
                        Triple("Ещё", Icons.Filled.MoreHoriz, 4)
                    )
                    tabs.forEach { item ->
                        NavigationBarItem(
                            selected = tab == item.third,
                            onClick = { tab = item.third },
                            icon = { Icon(item.second, contentDescription = item.first) },
                            label = { Text(item.first) }
                        )
                    }
                }
            }
        ) { padding ->
            Surface(Modifier.fillMaxSize().padding(padding), color = MaterialTheme.colorScheme.background) {
                when (tab) {
                    0 -> HomeScreen(lessons, homework, events, { tab = 1 }, { tab = 2 }, { tab = 3 }) { openOfficial(context, SCHOOL_URL) }
                    1 -> ScheduleScreen(lessons, subjects, onSave = { item ->
                        val i = lessons.indexOfFirst { it.id == item.id }
                        if (i >= 0) lessons[i] = item else lessons.add(item)
                        LocalStore.writeLessons(context, lessons); refreshAlarms()
                    }, onDelete = { id ->
                        lessons.removeAll { it.id == id }; LocalStore.writeLessons(context, lessons); refreshAlarms()
                    })
                    2 -> HomeworkScreen(homework, subjects, onSave = { item ->
                        val i = homework.indexOfFirst { it.id == item.id }
                        if (i >= 0) homework[i] = item else homework.add(item)
                        LocalStore.writeHomework(context, homework)
                    }, onDelete = { id ->
                        homework.removeAll { it.id == id }; LocalStore.writeHomework(context, homework)
                    })
                    3 -> CalendarScreen(events, subjects, onSave = { item ->
                        val i = events.indexOfFirst { it.id == item.id }
                        if (i >= 0) events[i] = item else events.add(item)
                        LocalStore.writeEvents(context, events); refreshAlarms()
                    }, onDelete = { id ->
                        events.removeAll { it.id == id }; LocalStore.writeEvents(context, events); refreshAlarms()
                    })
                    else -> MoreScreen(
                        dark, reminders, notes, subjects,
                        onDarkChange = { dark = it; LocalStore.writeDark(context, it) },
                        onToggleReminders = ::toggleReminders,
                        onNotesChange = { notes = it; LocalStore.writeNotes(context, it) },
                        onAddSubject = { subjects.add(it); LocalStore.writeSubjects(context, subjects) },
                        onDeleteSubject = { id -> subjects.removeAll { it.id == id }; LocalStore.writeSubjects(context, subjects) },
                        onExport = { exportLauncher.launch("moya-shkola-backup.json") },
                        onImport = { importLauncher.launch(arrayOf("application/json", "text/json", "text/plain")) },
                        onSchool = { openOfficial(context, SCHOOL_URL) },
                        onGosuslugi = { openOfficial(context, GOSUSLUGI_URL) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PageTitle(title: String, subtitle: String? = null, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            if (subtitle != null) Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (action != null) action()
    }
}

@Composable
private fun StatCard(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyCard(title: String, subtitle: String) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .55f))) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionText: String, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        TextButton(onClick = onAction) { Text(actionText) }
    }
}

@Composable
private fun CompactLessonCard(lesson: Lesson) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Text(lesson.time, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(lesson.subject, fontWeight = FontWeight.SemiBold)
                Text("Кабинет: " + lesson.room.ifBlank { "не указан" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (lesson.reminder) Icon(Icons.Filled.NotificationsActive, contentDescription = "Напоминание", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun EventCard(event: StudyEvent, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Event, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(event.title, fontWeight = FontWeight.SemiBold)
                Text(event.type + " · " + event.date + " · " + event.time, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (event.subject.isNotBlank()) Text(event.subject, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun HomeScreen(
    lessons: List<Lesson>, homework: List<Homework>, events: List<StudyEvent>,
    onSchedule: () -> Unit, onHomework: () -> Unit, onCalendar: () -> Unit, onSchool: () -> Unit
) {
    val today = LocalDate.now()
    val todayName = DAYS[today.dayOfWeek.value - 1]
    val todayLessons = lessons.filter { it.day == todayName }.sortedBy { it.time }
    val upcoming = events.filter { runCatching { LocalDate.parse(it.date) >= today }.getOrDefault(false) }.sortedBy { it.date + it.time }.firstOrNull()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            PageTitle("Моя школа", today.format(DateTimeFormatter.ofPattern("d MMMM · EEEE", RU)))
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Твой учебный день", color = Color.White.copy(alpha = .85f))
                    Text("Всё под контролем", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Уроки, задания и важные даты в одном месте.", color = Color.White.copy(alpha = .9f))
                    OutlinedButton(onClick = onSchedule) { Text("Открыть расписание", color = Color.White) }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Уроков сегодня", todayLessons.size.toString(), Icons.Filled.MenuBook, Modifier.weight(1f))
                StatCard("Заданий осталось", homework.count { !it.done }.toString(), Icons.Filled.Assignment, Modifier.weight(1f))
                StatCard("Событий впереди", events.count { runCatching { LocalDate.parse(it.date) >= today }.getOrDefault(false) }.toString(), Icons.Filled.Event, Modifier.weight(1f))
            }
        }
        item { SectionHeader("Сегодня", "К урокам", onSchedule) }
        if (todayLessons.isEmpty()) item { EmptyCard("На сегодня уроки не добавлены", "Добавь расписание, чтобы видеть его здесь.") }
        else items(todayLessons.take(4), key = { it.id }) { CompactLessonCard(it) }
        item { SectionHeader("Ближайшее событие", "К календарю", onCalendar) }
        item {
            if (upcoming == null) EmptyCard("Пока нет контрольных и экзаменов", "Добавь важную дату в календарь.")
            else EventCard(upcoming, onCalendar)
        }
        item {
            Button(onClick = onHomework, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Домашние задания")
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Официальный электронный дневник", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Вход и данные доступны только на официальной стороне сервиса.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onSchool, modifier = Modifier.fillMaxWidth()) { Text("Открыть ФГИС «Моя школа»") }
                }
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun ScheduleScreen(lessons: List<Lesson>, subjects: List<SubjectInfo>, onSave: (Lesson) -> Unit, onDelete: (Long) -> Unit) {
    var show by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Lesson?>(null) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            PageTitle("Расписание", "Нажми на урок, чтобы изменить") {
                IconButton(onClick = { editing = null; show = true }) { Icon(Icons.Filled.Add, contentDescription = "Добавить урок") }
            }
        }
        if (lessons.isEmpty()) item { EmptyCard("Расписание пока пустое", "Нажми +, чтобы добавить первый урок.") }
        items(lessons.sortedWith(compareBy<Lesson> { DAYS.indexOf(it.day) }.thenBy { it.time }), key = { it.id }) { lesson ->
            Card(Modifier.fillMaxWidth().clickable { editing = lesson; show = true }, shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(lesson.day + " · " + lesson.time, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(lesson.subject, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Кабинет: " + lesson.room.ifBlank { "не указан" }, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    if (lesson.reminder) Icon(Icons.Filled.NotificationsActive, contentDescription = "Напоминание", tint = MaterialTheme.colorScheme.primary)
                    IconButton(onClick = { editing = lesson; show = true }) { Icon(Icons.Filled.Edit, contentDescription = "Изменить") }
                    IconButton(onClick = { onDelete(lesson.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Удалить") }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
    if (show) LessonDialog(editing, subjects, { show = false }) { onSave(it); show = false }
}

@Composable
private fun LessonDialog(initial: Lesson?, subjects: List<SubjectInfo>, onDismiss: () -> Unit, onSave: (Lesson) -> Unit) {
    var subject by remember(initial) { mutableStateOf(initial?.subject.orEmpty()) }
    var day by remember(initial) { mutableStateOf(initial?.day ?: "Понедельник") }
    var time by remember(initial) { mutableStateOf(initial?.time ?: "08:30") }
    var room by remember(initial) { mutableStateOf(initial?.room.orEmpty()) }
    var reminder by remember(initial) { mutableStateOf(initial?.reminder ?: false) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новый урок" else "Изменить урок") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                if (subjects.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    subjects.take(3).forEach { FilterChip(subject == it.name, { subject = it.name }, label = { Text(it.name) }) }
                }
                OutlinedTextField(subject, { subject = it }, label = { Text("Предмет") }, singleLine = true)
                OutlinedTextField(day, { day = it }, label = { Text("День недели") }, singleLine = true)
                OutlinedTextField(time, { time = it }, label = { Text("Время ЧЧ:ММ") }, singleLine = true)
                OutlinedTextField(room, { room = it }, label = { Text("Кабинет") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(reminder, { reminder = it }); Spacer(Modifier.width(8.dp)); Text("Напомнить за 15 минут")
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = when {
                    subject.isBlank() -> "Укажи предмет"
                    day.trim() !in DAYS -> "Укажи день недели, например Понедельник"
                    !time.matches(Regex("^([01]\\d|2[0-3]):[0-5]\\d$")) -> "Время должно быть в формате 08:30"
                    else -> ""
                }
                if (error.isBlank()) onSave(Lesson(initial?.id ?: System.currentTimeMillis(), day.trim(), time, subject.trim(), room.trim(), reminder))
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun HomeworkScreen(homework: List<Homework>, subjects: List<SubjectInfo>, onSave: (Homework) -> Unit, onDelete: (Long) -> Unit) {
    var show by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Homework?>(null) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            PageTitle("Домашние задания", "Отмечай выполненное и следи за сроками") {
                IconButton(onClick = { editing = null; show = true }) { Icon(Icons.Filled.Add, contentDescription = "Добавить задание") }
            }
        }
        if (homework.isEmpty()) item { EmptyCard("Заданий пока нет", "Добавь домашнюю работу или проект.") }
        items(homework.sortedBy { it.done }, key = { it.id }) { task ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(task.done, { onSave(task.copy(done = it)) })
                    Column(Modifier.weight(1f).clickable { editing = task; show = true }) {
                        Text(task.title, fontWeight = FontWeight.SemiBold)
                        Text((task.subject.ifBlank { "Без предмета" }) + " · " + task.due.ifBlank { "без срока" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { editing = task; show = true }) { Icon(Icons.Filled.Edit, contentDescription = "Изменить") }
                    IconButton(onClick = { onDelete(task.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Удалить") }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
    if (show) HomeworkDialog(editing, subjects, { show = false }) { onSave(it); show = false }
}

@Composable
private fun HomeworkDialog(initial: Homework?, subjects: List<SubjectInfo>, onDismiss: () -> Unit, onSave: (Homework) -> Unit) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var subject by remember(initial) { mutableStateOf(initial?.subject.orEmpty()) }
    var due by remember(initial) { mutableStateOf(initial?.due.orEmpty()) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новое задание" else "Изменить задание") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Задание") })
                OutlinedTextField(subject, { subject = it }, label = { Text("Предмет") }, singleLine = true)
                if (subjects.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    subjects.take(3).forEach { FilterChip(subject == it.name, { subject = it.name }, label = { Text(it.name) }) }
                }
                OutlinedTextField(due, { due = it }, label = { Text("Срок (например, 15.12.2026)") }, singleLine = true)
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = if (title.isBlank()) "Напиши, что нужно сделать" else ""
                if (error.isBlank()) onSave(Homework(initial?.id ?: System.currentTimeMillis(), subject.trim(), title.trim(), due.trim(), initial?.done ?: false))
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun CalendarScreen(events: List<StudyEvent>, subjects: List<SubjectInfo>, onSave: (StudyEvent) -> Unit, onDelete: (Long) -> Unit) {
    var monthText by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val month = runCatching { YearMonth.parse(monthText) }.getOrDefault(YearMonth.now())
    var selected by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var show by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<StudyEvent?>(null) }
    val days = buildList<LocalDate?> {
        repeat(month.atDay(1).dayOfWeek.value - 1) { add(null) }
        for (i in 1..month.lengthOfMonth()) add(month.atDay(i))
        while (size % 7 != 0) add(null)
    }
    val selectedEvents = events.filter { it.date == selected }.sortedBy { it.time }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            PageTitle("Календарь", "Контрольные, экзамены и важные даты") {
                IconButton(onClick = { editing = null; show = true }) { Icon(Icons.Filled.Add, contentDescription = "Добавить событие") }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { monthText = month.minusMonths(1).toString() }) { Icon(Icons.Filled.ArrowBack, contentDescription = "Предыдущий месяц") }
                        Text(month.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", RU)).replaceFirstChar { it.uppercase(RU) }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { monthText = month.plusMonths(1).toString() }) { Icon(Icons.Filled.ArrowForward, contentDescription = "Следующий месяц") }
                    }
                    Row(Modifier.fillMaxWidth()) {
                        listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(it, style = MaterialTheme.typography.labelSmall) } }
                    }
                    LazyVerticalGrid(columns = GridCells.Fixed(7), modifier = Modifier.fillMaxWidth().height(if (days.size > 35) 300.dp else 255.dp), userScrollEnabled = false) {
                        items(days) { date ->
                            if (date == null) Box(Modifier.aspectRatio(1f))
                            else {
                                val isSelected = date.toString() == selected
                                val hasEvent = events.any { it.date == date.toString() }
                                Box(
                                    Modifier.padding(2.dp).aspectRatio(1f)
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .45f), RoundedCornerShape(12.dp))
                                        .clickable { selected = date.toString() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(date.dayOfMonth.toString(), color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                        if (hasEvent) Box(Modifier.size(5.dp).background(if (isSelected) Color.White else MaterialTheme.colorScheme.primary, CircleShape))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            val label = runCatching { LocalDate.parse(selected).format(DateTimeFormatter.ofPattern("d MMMM", RU)) }.getOrDefault(selected)
            SectionHeader(label, "Сегодня") { selected = LocalDate.now().toString(); monthText = YearMonth.now().toString() }
        }
        if (selectedEvents.isEmpty()) item { EmptyCard("На эту дату событий нет", "Выбери день или добавь событие.") }
        items(selectedEvents, key = { it.id }) { e ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(e.type, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                        Text(e.title, fontWeight = FontWeight.SemiBold)
                        Text(e.time + " · " + e.subject, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (e.reminder) Text("Напоминание за 15 минут", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { editing = e; show = true }) { Icon(Icons.Filled.Edit, contentDescription = "Изменить") }
                    IconButton(onClick = { onDelete(e.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Удалить") }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
    if (show) EventDialog(editing, selected, subjects, { show = false }) { onSave(it); show = false }
}

@Composable
private fun EventDialog(initial: StudyEvent?, selectedDate: String, subjects: List<SubjectInfo>, onDismiss: () -> Unit, onSave: (StudyEvent) -> Unit) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var date by remember(initial, selectedDate) { mutableStateOf(initial?.date ?: selectedDate) }
    var time by remember(initial) { mutableStateOf(initial?.time ?: "09:00") }
    var subject by remember(initial) { mutableStateOf(initial?.subject.orEmpty()) }
    var type by remember(initial) { mutableStateOf(initial?.type ?: "Контрольная") }
    var reminder by remember(initial) { mutableStateOf(initial?.reminder ?: true) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новое событие" else "Изменить событие") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Название") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("Контрольная", "Экзамен", "Другое").forEach { FilterChip(type == it, { type = it }, label = { Text(it) }) }
                }
                OutlinedTextField(date, { date = it }, label = { Text("Дата ГГГГ-ММ-ДД") }, singleLine = true)
                OutlinedTextField(time, { time = it }, label = { Text("Время ЧЧ:ММ") }, singleLine = true)
                OutlinedTextField(subject, { subject = it }, label = { Text("Предмет") }, singleLine = true)
                if (subjects.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    subjects.take(3).forEach { FilterChip(subject == it.name, { subject = it.name }, label = { Text(it.name) }) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(reminder, { reminder = it }); Spacer(Modifier.width(8.dp)); Text("Напомнить за 15 минут")
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = when {
                    title.isBlank() -> "Укажи название события"
                    runCatching { LocalDate.parse(date) }.isFailure -> "Дата должна быть в формате 2026-12-15"
                    !time.matches(Regex("^([01]\\d|2[0-3]):[0-5]\\d$")) -> "Время должно быть в формате 09:00"
                    else -> ""
                }
                if (error.isBlank()) onSave(StudyEvent(initial?.id ?: System.currentTimeMillis(), date, time, title.trim(), subject.trim(), type, reminder))
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun MoreScreen(
    dark: Boolean, reminders: Boolean, notes: String, subjects: List<SubjectInfo>,
    onDark: (Boolean) -> Unit, onToggleReminders: () -> Unit, onNotes: (String) -> Unit,
    onAddSubject: (SubjectInfo) -> Unit, onDeleteSubject: (Long) -> Unit,
    onExport: () -> Unit, onImport: () -> Unit, onSchool: () -> Unit, onGosuslugi: () -> Unit
) {
    var showSubject by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Spacer(Modifier.height(8.dp)); PageTitle("Настройки", "Личные данные остаются на устройстве") }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text("Тёмная тема", fontWeight = FontWeight.SemiBold); Text("Комфортный вид вечером", style = MaterialTheme.typography.bodySmall) }
                        Switch(dark, onDark)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text("Напоминания", fontWeight = FontWeight.SemiBold); Text("За 15 минут до уроков и событий", style = MaterialTheme.typography.bodySmall) }
                        Switch(reminders, { onToggleReminders() })
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Предметы и учителя", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { showSubject = true }) { Icon(Icons.Filled.Add, contentDescription = "Добавить предмет") }
            }
        }
        if (subjects.isEmpty()) item { EmptyCard("Справочник пуст", "Добавь предметы и имена учителей для подсказок.") }
        items(subjects, key = { it.id }) { item ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.name, fontWeight = FontWeight.SemiBold)
                        Text(item.teacher.ifBlank { "Учитель не указан" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteSubject(item.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Удалить предмет") }
                }
            }
        }
        item {
            Text("Мои заметки", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(notes, onNotes, Modifier.fillMaxWidth().height(145.dp), label = { Text("Личные записи") }, placeholder = { Text("Сохраняй важные заметки…") })
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.Backup, tint = MaterialTheme.colorScheme.primary, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Резервная копия", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                    Text("Сохраняй и восстанавливай расписание, задания, календарь, предметы и заметки в JSON-файл.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onExport, modifier = Modifier.fillMaxWidth()) { Text("Сохранить резервную копию") }
                    OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) { Text("Восстановить из файла") }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.School, tint = MaterialTheme.colorScheme.primary, contentDescription = null)
                    Text("Государственные сервисы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Вход выполняется на официальных сайтах. Приложение не запрашивает пароли и не получает оценки.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onSchool, modifier = Modifier.fillMaxWidth()) { Text("ФГИС «Моя школа»") }
                    OutlinedButton(onClick = onGosuslugi, modifier = Modifier.fillMaxWidth()) { Text("Госуслуги") }
                }
            }
        }
        item { Text("Версия 0.2.0 · независимый проект", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(12.dp)) }
    }
    if (showSubject) SubjectDialog({ showSubject = false }) { onAddSubject(it); showSubject = false }
}

@Composable
private fun SubjectDialog(onDismiss: () -> Unit, onSave: (SubjectInfo) -> Unit) {
    var name by remember { mutableStateOf("") }
    var teacher by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый предмет") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Предмет") }, singleLine = true)
                OutlinedTextField(teacher, { teacher = it }, label = { Text("Учитель") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onSave(SubjectInfo(System.currentTimeMillis(), name.trim(), teacher.trim())) }) { Text("Добавить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

private fun openOfficial(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure { Toast.makeText(context, "Не удалось открыть сайт", Toast.LENGTH_SHORT).show() }
}
