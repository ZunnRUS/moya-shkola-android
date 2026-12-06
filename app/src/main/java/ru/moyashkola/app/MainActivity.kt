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
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.os.Bundle
import android.provider.Settings
import android.content.ComponentName
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.viewinterop.AndroidView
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
private const val SCHOOL_URL = "https://www.gosuslugi.ru/myschool"
private const val GOSUSLUGI_URL = "https://www.gosuslugi.ru/"
private val DAYS = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
private val RU = Locale("ru", "RU")

private data class Lesson(val id: Long, val day: String, val time: String, val subject: String, val room: String, val reminder: Boolean = false)
private data class Homework(val id: Long, val subject: String, val title: String, val due: String, val done: Boolean)
private data class StudyEvent(val id: Long, val date: String, val time: String, val title: String, val subject: String, val type: String, val reminder: Boolean)
private data class SubjectInfo(val id: Long, val name: String, val teacher: String)
private data class Grade(
    val id: Long, val subject: String, val value: String, val date: String,
    val teacher: String, val comment: String
)
private data class BackupData(
    val lessons: List<Lesson>, val homework: List<Homework>, val events: List<StudyEvent>,
    val subjects: List<SubjectInfo>, val grades: List<Grade>, val notes: String,
    val dark: Boolean, val reminders: Boolean, val gradeNotifications: Boolean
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

    fun readGrades(context: Context): List<Grade> = runCatching {
        val a = JSONArray(prefs(context).getString("grades", "[]"))
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            Grade(o.optLong("id"), o.optString("subject"), o.optString("value"), o.optString("date"), o.optString("teacher"), o.optString("comment"))
        }
    }.getOrDefault(emptyList())

    fun writeGrades(context: Context, list: List<Grade>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("id", it.id).put("subject", it.subject).put("value", it.value).put("date", it.date).put("teacher", it.teacher).put("comment", it.comment)) }
        prefs(context).edit().putString("grades", a.toString()).apply()
    }


    fun readNotificationInbox(context: Context): List<JSONObject> = runCatching {
        val a = JSONArray(prefs(context).getString("school_notification_inbox", "[]"))
        (0 until a.length()).mapNotNull { a.optJSONObject(it) }
    }.getOrDefault(emptyList())

    fun notificationAccessEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        return enabled.split(":").any { ComponentName.unflattenFromString(it)?.packageName == context.packageName }
    }

    fun readGradeNotifications(context: Context) = prefs(context).getBoolean("gradeNotifications", false)
    fun writeGradeNotifications(context: Context, value: Boolean) = prefs(context).edit().putBoolean("gradeNotifications", value).apply()

    fun readNotes(context: Context) = prefs(context).getString("notes", "") ?: ""
    fun writeNotes(context: Context, value: String) = prefs(context).edit().putString("notes", value).apply()
    fun readDark(context: Context) = prefs(context).getBoolean("dark", false)
    fun writeDark(context: Context, value: Boolean) = prefs(context).edit().putBoolean("dark", value).apply()
    fun readReminders(context: Context) = prefs(context).getBoolean("reminders", false)
    fun writeReminders(context: Context, value: Boolean) = prefs(context).edit().putBoolean("reminders", value).apply()

    fun export(data: BackupData): String {
        val root = JSONObject().put("schemaVersion", 3).put("notes", data.notes).put("dark", data.dark).put("reminders", data.reminders).put("gradeNotifications", data.gradeNotifications)
        root.put("lessons", JSONArray().also { a -> data.lessons.forEach { a.put(JSONObject().put("id", it.id).put("day", it.day).put("time", it.time).put("subject", it.subject).put("room", it.room).put("reminder", it.reminder)) } })
        root.put("homework", JSONArray().also { a -> data.homework.forEach { a.put(JSONObject().put("id", it.id).put("subject", it.subject).put("title", it.title).put("due", it.due).put("done", it.done)) } })
        root.put("events", JSONArray().also { a -> data.events.forEach { a.put(JSONObject().put("id", it.id).put("date", it.date).put("time", it.time).put("title", it.title).put("subject", it.subject).put("type", it.type).put("reminder", it.reminder)) } })
        root.put("subjects", JSONArray().also { a -> data.subjects.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("teacher", it.teacher)) } })
        root.put("grades", JSONArray().also { a -> data.grades.forEach { a.put(JSONObject().put("id", it.id).put("subject", it.subject).put("value", it.value).put("date", it.date).put("teacher", it.teacher).put("comment", it.comment)) } })
        return root.toString(2)
    }

    fun parseBackup(raw: String): BackupData? = runCatching {
        val root = JSONObject(raw)
        require(root.optInt("schemaVersion") in 1..3)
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
        val ga = array("grades")
        val grades = (0 until ga.length()).mapNotNull { i ->
            val o = ga.optJSONObject(i) ?: return@mapNotNull null
            Grade(o.optLong("id"), o.optString("subject"), o.optString("value"), o.optString("date"), o.optString("teacher"), o.optString("comment"))
        }
        BackupData(lessons, homework, events, subjects, grades, root.optString("notes"), root.optBoolean("dark"), root.optBoolean("reminders"), root.optBoolean("gradeNotifications"))
    }.getOrNull()

    fun restore(context: Context, d: BackupData) {
        writeLessons(context, d.lessons); writeHomework(context, d.homework); writeEvents(context, d.events)
        writeSubjects(context, d.subjects); writeGrades(context, d.grades)
        writeNotes(context, d.notes); writeDark(context, d.dark); writeReminders(context, d.reminders)
        writeGradeNotifications(context, d.gradeNotifications)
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

private object GradeNotifier {
    fun notify(context: Context, grade: Grade) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = "moya_shkola_grades"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(channel, "Новые оценки", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, channel) else Notification.Builder(context)
        val openApp = PendingIntent.getActivity(
            context, 7001, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = builder
            .setSmallIcon(android.R.drawable.star_big_on)
            .setContentTitle("Оценка добавлена")
            .setContentText(grade.subject + ": " + grade.value)
            .setStyle(Notification.BigTextStyle().bigText(grade.subject + " · " + grade.value + " · " + grade.date))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify((grade.id xor (grade.id ushr 32)).toInt(), notification)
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
    var serviceUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var serviceTitle by rememberSaveable { mutableStateOf("Государственный сервис") }
    var pendingBackup by remember { mutableStateOf<BackupData?>(null) }
    var dark by remember { mutableStateOf(LocalStore.readDark(context)) }
    var reminders by remember { mutableStateOf(LocalStore.readReminders(context)) }
    var gradeNotifications by remember { mutableStateOf(LocalStore.readGradeNotifications(context)) }
    var notificationAccess by remember { mutableStateOf(LocalStore.notificationAccessEnabled(context)) }
    var showNotificationInbox by remember { mutableStateOf(false) }
    val lessons = remember { mutableStateListOf<Lesson>().apply { addAll(LocalStore.readLessons(context)) } }
    val homework = remember { mutableStateListOf<Homework>().apply { addAll(LocalStore.readHomework(context)) } }
    val events = remember { mutableStateListOf<StudyEvent>().apply { addAll(LocalStore.readEvents(context)) } }
    val subjects = remember { mutableStateListOf<SubjectInfo>().apply { addAll(LocalStore.readSubjects(context)) } }
    val grades = remember { mutableStateListOf<Grade>().apply { addAll(LocalStore.readGrades(context)) } }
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
    val gradePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        gradeNotifications = granted
        LocalStore.writeGradeNotifications(context, granted)
        if (!granted) Toast.makeText(context, "Уведомления об оценках отключены", Toast.LENGTH_LONG).show()
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            val snapshot = BackupData(lessons.toList(), homework.toList(), events.toList(), subjects.toList(), grades.toList(), notes, dark, reminders, gradeNotifications)
            context.contentResolver.openOutputStream(uri)?.use { it.write(LocalStore.export(snapshot).toByteArray(Charsets.UTF_8)) }
                ?: error("Не удалось открыть файл")
        }.onSuccess { Toast.makeText(context, "Резервная копия сохранена", Toast.LENGTH_SHORT).show() }
            .onFailure { Toast.makeText(context, "Не удалось сохранить копию", Toast.LENGTH_LONG).show() }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Не удалось прочитать файл")
            val backup = LocalStore.parseBackup(raw) ?: error("Файл резервной копии повреждён")
            pendingBackup = backup
        }.onSuccess {
            Toast.makeText(context, "Проверь данные и подтверди восстановление", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(context, "Ошибка чтения копии: " + it.message, Toast.LENGTH_LONG).show()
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

    fun toggleGradeNotifications() {
        if (gradeNotifications) {
            gradeNotifications = false
            LocalStore.writeGradeNotifications(context, false)
        } else if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            gradePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            gradeNotifications = true
            LocalStore.writeGradeNotifications(context, true)
        }
    }

    fun openService(url: String, title: String) {
        serviceUrl = url
        serviceTitle = title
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
                if (serviceUrl == null) {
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
                                selected = tab == item.third || (tab == 5 && item.third == 4),
                                onClick = { tab = item.third },
                                icon = { Icon(item.second, contentDescription = item.first) },
                                label = { Text(item.first) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Surface(Modifier.fillMaxSize().padding(padding), color = MaterialTheme.colorScheme.background) {
                if (serviceUrl != null) {
                    OfficialBrowserScreen(serviceUrl!!, serviceTitle, onClose = { serviceUrl = null })
                } else {
                    when (tab) {
                        0 -> HomeScreen(lessons, homework, events, { tab = 1 }, { tab = 2 }, { tab = 3 }) {
                            openService(SCHOOL_URL, "ФГИС «Моя школа»")
                        }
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
                        5 -> GradesScreen(grades, subjects, onSave = { item ->
                            val i = grades.indexOfFirst { it.id == item.id }
                            if (i >= 0) grades[i] = item else {
                                grades.add(item)
                                if (gradeNotifications) GradeNotifier.notify(context, item)
                            }
                            LocalStore.writeGrades(context, grades)
                        }, onDelete = { id ->
                            grades.removeAll { it.id == id }; LocalStore.writeGrades(context, grades)
                        }, onOpenSchool = { openService(SCHOOL_URL, "Электронный дневник") })
                        else -> MoreScreen(
                            dark, reminders, gradeNotifications, notes, subjects,
                            notificationAccess = notificationAccess,
                            onNotificationAccess = { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }.onFailure { Toast.makeText(context, "Не удалось открыть настройки доступа", Toast.LENGTH_LONG).show() } },
                            onShowInbox = { notificationAccess = LocalStore.notificationAccessEnabled(context); showNotificationInbox = true },
                            onDark = { dark = it; LocalStore.writeDark(context, it) },
                            onToggleReminders = ::toggleReminders,
                            onToggleGradeNotifications = ::toggleGradeNotifications,
                            onGrades = { tab = 5 },
                            onNotes = { notes = it; LocalStore.writeNotes(context, it) },
                            onAddSubject = { subjects.add(it); LocalStore.writeSubjects(context, subjects) },
                            onDeleteSubject = { id -> subjects.removeAll { it.id == id }; LocalStore.writeSubjects(context, subjects) },
                            onExport = { exportLauncher.launch("moya-shkola-backup.json") },
                            onImport = { importLauncher.launch(arrayOf("application/json", "text/json", "text/plain")) },
                            onSchool = { openService(SCHOOL_URL, "ФГИС «Моя школа»") },
                            onGosuslugi = { openService(GOSUSLUGI_URL, "Госуслуги") }
                        )
                    }
                }
            }
        }
        if (showNotificationInbox) NotificationInboxDialog(LocalStore.readNotificationInbox(context), onDismiss = { showNotificationInbox = false })
        pendingBackup?.let { backup ->
            AlertDialog(
                onDismissRequest = { pendingBackup = null },
                title = { Text("Восстановить резервную копию?") },
                text = { Text("Текущие расписание, задания, оценки, заметки и настройки будут заменены данными из файла. Перед продолжением убедись, что у тебя есть копия текущих данных.") },
                confirmButton = {
                    TextButton(onClick = {
                        LocalStore.restore(context, backup)
                        lessons.clear(); lessons.addAll(backup.lessons)
                        homework.clear(); homework.addAll(backup.homework)
                        events.clear(); events.addAll(backup.events)
                        subjects.clear(); subjects.addAll(backup.subjects)
                        grades.clear(); grades.addAll(backup.grades)
                        notes = backup.notes
                        dark = backup.dark
                        reminders = backup.reminders
                        gradeNotifications = backup.gradeNotifications
                        pendingBackup = null
                        refreshAlarms()
                        Toast.makeText(context, "Резервная копия восстановлена", Toast.LENGTH_SHORT).show()
                    }) { Text("Восстановить") }
                },
                dismissButton = {
                    TextButton(onClick = { pendingBackup = null }) { Text("Отмена") }
                }
            )
        }
    }
}


@Composable
private fun GradesScreen(
    grades: List<Grade>,
    subjects: List<SubjectInfo>,
    onSave: (Grade) -> Unit,
    onDelete: (Long) -> Unit,
    onOpenSchool: () -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Grade?>(null) }
    val numericGrades = grades.mapNotNull { it.value.toIntOrNull()?.takeIf { value -> value in 1..5 } }
    val average = if (numericGrades.isEmpty()) "—" else String.format(RU, "%.2f", numericGrades.average())
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            PageTitle("Оценки", "Твой личный журнал") {
                IconButton(onClick = { editing = null; showDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Добавить оценку")
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Средний балл", color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(average, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("По числовым оценкам от 1 до 5", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text("★", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Связь с официальным дневником", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Официальный дневник можно открыть ниже. Автоматический перенос оценок в этот список пока не подключён: для него требуется разрешённый интерфейс и доступ оператора системы. Записи здесь добавляются вручную.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onOpenSchool, modifier = Modifier.fillMaxWidth()) {
                        Text("Открыть официальный дневник")
                    }
                }
            }
        }
        item { SectionHeader("Все оценки", "Добавить", onAction = { editing = null; showDialog = true }) }
        if (grades.isEmpty()) {
            item { EmptyCard("Оценок пока нет", "Добавь оценку вручную или открой официальный дневник.") }
        }
        items(grades.sortedWith(compareByDescending<Grade> { it.date }.thenByDescending { it.id }), key = { it.id }) { grade ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                        Text(grade.value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(grade.subject, fontWeight = FontWeight.SemiBold)
                        Text(grade.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (grade.teacher.isNotBlank()) Text(grade.teacher, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (grade.comment.isNotBlank()) Text(grade.comment, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { editing = grade; showDialog = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Изменить оценку")
                    }
                    IconButton(onClick = { onDelete(grade.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Удалить оценку")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
    if (showDialog) GradeDialog(editing, subjects, onDismiss = { showDialog = false }) {
        onSave(it)
        showDialog = false
    }
}

@Composable
private fun GradeDialog(
    initial: Grade?,
    subjects: List<SubjectInfo>,
    onDismiss: () -> Unit,
    onSave: (Grade) -> Unit
) {
    var subject by remember(initial) { mutableStateOf(initial?.subject.orEmpty()) }
    var value by remember(initial) { mutableStateOf(initial?.value.orEmpty()) }
    var date by remember(initial) { mutableStateOf(initial?.date ?: LocalDate.now().toString()) }
    var teacher by remember(initial) { mutableStateOf(initial?.teacher.orEmpty()) }
    var comment by remember(initial) { mutableStateOf(initial?.comment.orEmpty()) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новая оценка" else "Изменить оценку") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(subject, { subject = it }, label = { Text("Предмет") }, singleLine = true)
                if (subjects.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        subjects.take(3).forEach { item ->
                            FilterChip(subject == item.name, { subject = item.name }, label = { Text(item.name) })
                        }
                    }
                }
                OutlinedTextField(value, { value = it }, label = { Text("Оценка (например, 5 или зачёт)") }, singleLine = true)
                OutlinedTextField(date, { date = it }, label = { Text("Дата ГГГГ-ММ-ДД") }, singleLine = true)
                OutlinedTextField(teacher, { teacher = it }, label = { Text("Учитель (необязательно)") }, singleLine = true)
                OutlinedTextField(comment, { comment = it }, label = { Text("Комментарий (необязательно)") })
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = when {
                    subject.isBlank() -> "Укажи предмет"
                    value.isBlank() -> "Укажи оценку"
                    runCatching { LocalDate.parse(date) }.isFailure -> "Дата должна быть в формате 2026-12-06"
                    else -> ""
                }
                if (error.isBlank()) {
                    onSave(Grade(initial?.id ?: System.currentTimeMillis(), subject.trim(), value.trim(), date, teacher.trim(), comment.trim()))
                }
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun OfficialBrowserScreen(url: String, title: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val webView = remember(url) {
        WebView(context).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                safeBrowsingEnabled = true
            }
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val target = request?.url ?: return true
                    val host = target.host?.lowercase(Locale.ROOT) ?: return true
                    val officialHost =
                        host == "gosuslugi.ru" || host.endsWith(".gosuslugi.ru") ||
                        host == "myschool.edu.ru" || host.endsWith(".myschool.edu.ru")
                    if (target.scheme == "https" && officialHost) return false
                    if (target.scheme == "https") {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, target)) }
                            .onFailure { Toast.makeText(context, "Не удалось открыть внешнюю ссылку", Toast.LENGTH_SHORT).show() }
                    }
                    return true
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: android.webkit.SslErrorHandler?,
                    error: android.net.http.SslError?
                ) {
                    handler?.cancel()
                }
            }
            webChromeClient = WebChromeClient()
            loadUrl(url)
        }
    }
    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }
    BackHandler(enabled = true) {
        if (webView.canGoBack()) webView.goBack() else onClose()
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (webView.canGoBack()) webView.goBack() else onClose() }) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Назад")
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("Официальный сайт · защищённое соединение", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            IconButton(onClick = { webView.reload() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Обновить страницу")
            }
            IconButton(onClick = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webView.url ?: url))) }
            }) {
                Icon(Icons.Filled.OpenInBrowser, contentDescription = "Открыть в браузере")
            }
        }
        AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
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
    dark: Boolean, reminders: Boolean, gradeNotifications: Boolean, notes: String, subjects: List<SubjectInfo>,
    onDark: (Boolean) -> Unit, onToggleReminders: () -> Unit, onToggleGradeNotifications: () -> Unit,
    onGrades: () -> Unit, onNotes: (String) -> Unit,
    onAddSubject: (SubjectInfo) -> Unit, onDeleteSubject: (Long) -> Unit,
    onExport: () -> Unit, onImport: () -> Unit, onSchool: () -> Unit, onGosuslugi: () -> Unit,
    notificationAccess: Boolean, onNotificationAccess: () -> Unit, onShowInbox: () -> Unit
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Уведомления об оценках", fontWeight = FontWeight.SemiBold)
                            Text("Когда вручную добавляешь новую оценку", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(gradeNotifications, { onToggleGradeNotifications() })
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Импорт уведомлений школы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(if (notificationAccess) "Доступ Android включён. Новые уведомления от распознаваемых школьных приложений будут сохраняться во входящих." else "Разреши доступ к уведомлениям, чтобы приложение могло получать сообщения от школьного сервиса. Содержимое других приложений не сохраняется.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onNotificationAccess, modifier = Modifier.fillMaxWidth()) { Text(if (notificationAccess) "Настроить доступ к уведомлениям" else "Разрешить доступ к уведомлениям") }
                    OutlinedButton(onClick = onShowInbox, modifier = Modifier.fillMaxWidth()) { Text("Открыть входящие уведомления") }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Мои оценки", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Личный журнал и средний балл", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = onGrades) { Text("Открыть") }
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
                    Text("Сохраняй и восстанавливай расписание, задания, календарь, оценки, предметы и заметки в JSON-файл.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    Text("Сайты открываются прямо здесь в защищённом окне. Приложение не читает и не сохраняет введённые пароли или коды.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onSchool, modifier = Modifier.fillMaxWidth()) { Text("ФГИС «Моя школа»") }
                    OutlinedButton(onClick = onGosuslugi, modifier = Modifier.fillMaxWidth()) { Text("Госуслуги") }
                }
            }
        }
        item { Text("Версия 0.3.0 · независимый проект", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(12.dp)) }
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

@Composable
private fun NotificationInboxDialog(entries: List<JSONObject>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Уведомления школы") },
        text = {
            if (entries.isEmpty()) Text("Пока нет сохранённых уведомлений. После разрешения доступа новые сообщения от поддерживаемых школьных приложений появятся здесь.")
            else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(entries.asReversed()) { item ->
                    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)).padding(10.dp)) {
                        Text(item.optString("title", "Уведомление"), fontWeight = FontWeight.SemiBold)
                        Text(item.optString("text", ""), style = MaterialTheme.typography.bodySmall)
                        Text(item.optString("time", ""), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}
