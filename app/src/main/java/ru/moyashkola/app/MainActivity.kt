package ru.moyashkola.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

private const val PREFS = "moya_shkola"
private const val SCHOOL_URL = "https://myschool.edu.ru/"
private const val GOSUSLUGI_URL = "https://www.gosuslugi.ru/"

private data class Lesson(val id: Long, val day: String, val time: String, val subject: String, val room: String)
private data class Homework(val id: Long, val subject: String, val title: String, val due: String, val done: Boolean)

private object LocalStore {
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun readLessons(context: Context): List<Lesson> = runCatching {
        val array = JSONArray(prefs(context).getString("lessons", "[]"))
        (0 until array.length()).mapNotNull { i ->
            val item = array.optJSONObject(i) ?: return@mapNotNull null
            Lesson(item.optLong("id"), item.optString("day"), item.optString("time"), item.optString("subject"), item.optString("room"))
        }
    }.getOrDefault(emptyList())

    fun writeLessons(context: Context, list: List<Lesson>) {
        val array = JSONArray()
        list.forEach { array.put(JSONObject().put("id", it.id).put("day", it.day).put("time", it.time).put("subject", it.subject).put("room", it.room)) }
        prefs(context).edit().putString("lessons", array.toString()).apply()
    }

    fun readHomework(context: Context): List<Homework> = runCatching {
        val array = JSONArray(prefs(context).getString("homework", "[]"))
        (0 until array.length()).mapNotNull { i ->
            val item = array.optJSONObject(i) ?: return@mapNotNull null
            Homework(item.optLong("id"), item.optString("subject"), item.optString("title"), item.optString("due"), item.optBoolean("done"))
        }
    }.getOrDefault(emptyList())

    fun writeHomework(context: Context, list: List<Homework>) {
        val array = JSONArray()
        list.forEach { array.put(JSONObject().put("id", it.id).put("subject", it.subject).put("title", it.title).put("due", it.due).put("done", it.done)) }
        prefs(context).edit().putString("homework", array.toString()).apply()
    }

    fun readNotes(context: Context) = prefs(context).getString("notes", "") ?: ""
    fun writeNotes(context: Context, value: String) = prefs(context).edit().putString("notes", value).apply()
    fun readDark(context: Context) = prefs(context).getBoolean("dark", false)
    fun writeDark(context: Context, value: Boolean) = prefs(context).edit().putBoolean("dark", value).apply()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MoyaShkolaApp() }
    }
}

@Composable
private fun MoyaShkolaApp() {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var dark by remember { mutableStateOf(LocalStore.readDark(context)) }
    val lessons = remember { mutableStateListOf<Lesson>().apply { addAll(LocalStore.readLessons(context)) } }
    val homework = remember { mutableStateListOf<Homework>().apply { addAll(LocalStore.readHomework(context)) } }
    var notes by remember { mutableStateOf(LocalStore.readNotes(context)) }

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    val tabs = listOf(
                        "Главная" to Icons.Filled.Home,
                        "Расписание" to Icons.Filled.CalendarMonth,
                        "Задания" to Icons.Filled.Assignment,
                        "Заметки" to Icons.Filled.EditNote,
                        "Ещё" to Icons.Filled.MoreHoriz
                    )
                    tabs.forEachIndexed { index, pair ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(pair.second, contentDescription = pair.first) },
                            label = { Text(pair.first) }
                        )
                    }
                }
            }
        ) { padding ->
            Surface(Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    0 -> HomeScreen(lessons, homework, { tab = 1 }, { tab = 2 }) {
                        openOfficial(context, SCHOOL_URL)
                    }
                    1 -> ScheduleScreen(
                        lessons,
                        { item -> lessons.add(item); LocalStore.writeLessons(context, lessons) },
                        { id -> lessons.removeAll { it.id == id }; LocalStore.writeLessons(context, lessons) }
                    )
                    2 -> HomeworkScreen(
                        homework,
                        { item -> homework.add(item); LocalStore.writeHomework(context, homework) },
                        { item ->
                            val index = homework.indexOfFirst { it.id == item.id }
                            if (index >= 0) homework[index] = item
                            LocalStore.writeHomework(context, homework)
                        },
                        { id -> homework.removeAll { it.id == id }; LocalStore.writeHomework(context, homework) }
                    )
                    3 -> NotesScreen(notes) { notes = it; LocalStore.writeNotes(context, it) }
                    else -> MoreScreen(
                        dark,
                        { dark = it; LocalStore.writeDark(context, it) },
                        { openOfficial(context, SCHOOL_URL) },
                        { openOfficial(context, GOSUSLUGI_URL) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    lessons: List<Lesson>,
    homework: List<Homework>,
    onOpenSchedule: () -> Unit,
    onOpenHomework: () -> Unit,
    onOpenOfficial: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Моя школа", style = MaterialTheme.typography.headlineMedium)
        Text("Твой помощник в учёбе")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Твой учебный день", style = MaterialTheme.typography.titleLarge)
                Text("Уроков в расписании: ${lessons.size}")
                Text("Невыполненных заданий: ${homework.count { !it.done }}")
                Button(onClick = onOpenSchedule) { Text("Открыть расписание") }
                Button(onClick = onOpenHomework) { Text("Домашние задания") }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Официальный дневник", style = MaterialTheme.typography.titleLarge)
                Text("Открой ФГИС «Моя школа» в браузере.")
                Button(onClick = onOpenOfficial) { Text("Перейти на официальный сайт") }
            }
        }
    }
}

@Composable
private fun ScheduleScreen(lessons: List<Lesson>, onAdd: (Lesson) -> Unit, onDelete: (Long) -> Unit) {
    var showDialog by remember { mutableStateOf(false) }
    var subject by remember { mutableStateOf("") }
    var day by remember { mutableStateOf("Понедельник") }
    var time by remember { mutableStateOf("08:30") }
    var room by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Расписание", style = MaterialTheme.typography.headlineMedium)
            IconButton(onClick = { showDialog = true }) { Icon(Icons.Filled.Add, contentDescription = "Добавить урок") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(lessons.sortedWith(compareBy<Lesson> { it.day }.thenBy { it.time }), key = { it.id }) { lesson ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${lesson.day} · ${lesson.time}", style = MaterialTheme.typography.labelLarge)
                            Text(lesson.subject, style = MaterialTheme.typography.titleMedium)
                            Text("Кабинет: ${lesson.room.ifBlank { "не указан" }}")
                        }
                        IconButton(onClick = { onDelete(lesson.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Удалить") }
                    }
                }
            }
        }
    }
    if (showDialog) AlertDialog(
        onDismissRequest = { showDialog = false },
        title = { Text("Новый урок") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Предмет") }, singleLine = true)
                OutlinedTextField(value = day, onValueChange = { day = it }, label = { Text("День недели") }, singleLine = true)
                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Время") }, singleLine = true)
                OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Кабинет") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (subject.isNotBlank()) {
                    onAdd(Lesson(System.currentTimeMillis(), day.ifBlank { "Понедельник" }, time, subject.trim(), room.trim()))
                    subject = ""; room = ""; showDialog = false
                }
            }) { Text("Добавить") }
        },
        dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Отмена") } }
    )
}

@Composable
private fun HomeworkScreen(
    homework: List<Homework>,
    onAdd: (Homework) -> Unit,
    onChange: (Homework) -> Unit,
    onDelete: (Long) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var subject by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var due by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Домашние задания", style = MaterialTheme.typography.headlineMedium)
            IconButton(onClick = { showDialog = true }) { Icon(Icons.Filled.Add, contentDescription = "Добавить задание") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(homework, key = { it.id }) { task ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = task.done, onCheckedChange = { onChange(task.copy(done = it)) })
                        Column(Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleMedium)
                            Text("${task.subject} · ${task.due}")
                        }
                        IconButton(onClick = { onDelete(task.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Удалить") }
                    }
                }
            }
        }
    }
    if (showDialog) AlertDialog(
        onDismissRequest = { showDialog = false },
        title = { Text("Новое задание") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Задание") }, singleLine = true)
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Предмет") }, singleLine = true)
                OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Срок (например, 12.12)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) {
                    onAdd(Homework(System.currentTimeMillis(), subject.trim(), title.trim(), due.trim(), false))
                    title = ""; subject = ""; due = ""; showDialog = false
                }
            }) { Text("Добавить") }
        },
        dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Отмена") } }
    )
}

@Composable
private fun NotesScreen(notes: String, onChange: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Мои заметки", style = MaterialTheme.typography.headlineMedium)
        Text("Записи сохраняются только на этом устройстве.")
        OutlinedTextField(
            value = notes,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().weight(1f),
            label = { Text("Личные заметки") },
            placeholder = { Text("Запиши важные мысли, темы и вопросы…") }
        )
    }
}

@Composable
private fun MoreScreen(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    onSchool: () -> Unit,
    onGosuslugi: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Ещё", style = MaterialTheme.typography.headlineMedium)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Тёмная тема")
            Switch(checked = dark, onCheckedChange = onDarkChange)
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.School, contentDescription = null)
                Text("Государственные сервисы", style = MaterialTheme.typography.titleLarge)
                Text("Вход и работа с данными выполняются только на официальных сайтах.")
                Button(onClick = onSchool, modifier = Modifier.fillMaxWidth()) { Text("ФГИС «Моя школа»") }
                Button(onClick = onGosuslugi, modifier = Modifier.fillMaxWidth()) { Text("Госуслуги") }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Версия 0.1.0 · независимый проект")
    }
}

private fun openOfficial(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
        Toast.makeText(context, "Не удалось открыть сайт", Toast.LENGTH_SHORT).show()
    }
}
