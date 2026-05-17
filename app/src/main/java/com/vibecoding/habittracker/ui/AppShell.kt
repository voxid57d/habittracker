package com.vibecoding.habittracker.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.FileProvider
import com.vibecoding.habittracker.model.HabitFrequency
import com.vibecoding.habittracker.model.MainSection
import com.vibecoding.habittracker.model.TrackerState
import com.vibecoding.habittracker.viewmodel.TrackerViewModel
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun HabitTrackerApp(viewModel: TrackerViewModel) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("habit_tracker_ui", android.content.Context.MODE_PRIVATE)
    }
    var isDarkMode by remember {
        mutableStateOf(preferences.getBoolean("dark_mode", false))
    }
    var isSoundEnabled by remember {
        mutableStateOf(preferences.getBoolean("sound_enabled", true))
    }
    val scheme = if (isDarkMode) {
        darkColorScheme(
            primary = Color(0xFF71D5BD),
            secondary = Color(0xFFE8C16A),
            tertiary = Color(0xFFB7C8FF),
            background = Color(0xFF101412),
            surface = Color(0xFF171D1A),
            surfaceVariant = Color(0xFF26312D),
            onPrimary = Color(0xFF08241C),
            onBackground = Color(0xFFE8F0EB),
            onSurface = Color(0xFFE8F0EB),
            onSurfaceVariant = Color(0xFFB9C7C0)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF1E6B59),
            secondary = Color(0xFFD8A84E),
            tertiary = Color(0xFF6E7FC9),
            background = Color(0xFFFAF8F2),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFE9E3D7),
            onPrimary = Color.White,
            onBackground = Color(0xFF3B3B41),
            onSurface = Color(0xFF3B3B41),
            onSurfaceVariant = Color(0xFF6B686F)
        )
    }

    MaterialTheme(colorScheme = scheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = scheme.background) {
            AppShell(
                viewModel = viewModel,
                isSoundEnabled = isSoundEnabled,
                onSoundToggle = {
                    isSoundEnabled = !isSoundEnabled
                    preferences.edit().putBoolean("sound_enabled", isSoundEnabled).apply()
                },
                isDarkMode = isDarkMode,
                onDarkModeToggle = {
                    isDarkMode = !isDarkMode
                    preferences.edit().putBoolean("dark_mode", isDarkMode).apply()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun AppShell(
    viewModel: TrackerViewModel,
    isSoundEnabled: Boolean,
    onSoundToggle: () -> Unit,
    isDarkMode: Boolean,
    onDarkModeToggle: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val sections = remember { MainSection.entries }
    val pagerState = rememberPagerState(pageCount = { sections.size })
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val selectedSection = sections[pagerState.currentPage]
    var pendingImportJson by remember { mutableStateOf<String?>(null) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult

        runCatching {
            val jsonText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Could not read backup")
            JSONObject(jsonText)
            jsonText
        }.onSuccess { jsonText ->
            pendingImportJson = jsonText
        }.onFailure {
            Toast.makeText(context, "Import failed", Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Habit Tracker", fontWeight = FontWeight.Bold)
                        Text(
                            todayLabel(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    Row {
                        IconButton(onClick = { shareBackup(context, state) }) {
                            Text("Ex", fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) }) {
                            Text("Im", fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onSoundToggle) {
                            Text(if (isSoundEnabled) "S" else "M", fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onDarkModeToggle) {
                            Text(if (isDarkMode) "L" else "D", fontWeight = FontWeight.Bold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                sections.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = selectedSection == item,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                        icon = { NavDot(selectedSection == item, item.label.take(1)) },
                        label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (sections[page]) {
                    MainSection.Habits -> HabitsScreen(state.habits, viewModel, isSoundEnabled)
                    MainSection.Reading -> ReadingScreen(state.books, viewModel)
                    MainSection.Finance -> FinanceScreen(state.salaryEntries, viewModel)
                }
            }
        }
    }

    pendingImportJson?.let { jsonText ->
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            title = { Text("Import backup?") },
            text = { Text("This will replace your current habits, reading list, and salary entries with the backup file.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.replaceFromBackup(jsonText)
                        pendingImportJson = null
                        Toast.makeText(context, "Backup imported", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportJson = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun shareBackup(context: Context, state: TrackerState) {
    val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm"))
    val backup = encodeBackup(state, timestamp).toString(2)
    val backupDir = File(context.cacheDir, "backups").apply { mkdirs() }
    val backupFile = File(backupDir, "habittracker-backup-$timestamp.json").apply {
        writeText(backup)
    }
    val backupUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        backupFile
    )
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_SUBJECT, "Habit Tracker backup $timestamp")
        putExtra(Intent.EXTRA_TEXT, backup)
        putExtra(Intent.EXTRA_STREAM, backupUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    context.startActivity(
        Intent.createChooser(sendIntent, "Export Habit Tracker backup")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

private fun encodeBackup(state: TrackerState, timestamp: String): JSONObject = JSONObject()
    .put("app", "Habit Tracker")
    .put("version", 1)
    .put("exportedAt", timestamp)
    .put(
        "habits",
        JSONArray(
            state.habits.map { habit ->
                JSONObject()
                    .put("id", habit.id)
                    .put("title", habit.title)
                    .put("frequency", encodeFrequency(habit.frequency))
                    .put("completions", JSONArray(habit.completions.map { it.toString() }))
            }
        )
    )
    .put(
        "books",
        JSONArray(
            state.books.map { book ->
                JSONObject()
                    .put("id", book.id)
                    .put("title", book.title)
                    .put("author", book.author)
                    .put("totalPages", book.totalPages)
                    .put("currentPage", book.currentPage)
                    .put("startDate", book.startDate?.toString())
                    .put("finishedDate", book.finishedDate?.toString())
                    .put("status", book.status.name)
            }
        )
    )
    .put(
        "salaryEntries",
        JSONArray(
            state.salaryEntries.map { entry ->
                JSONObject()
                    .put("id", entry.id)
                    .put("month", entry.month)
                    .put("amount", entry.amount)
                    .put("note", entry.note)
            }
        )
    )

private fun encodeFrequency(frequency: HabitFrequency): JSONObject = when (frequency) {
    HabitFrequency.Daily -> JSONObject().put("type", "daily")
    is HabitFrequency.EveryNDays -> JSONObject()
        .put("type", "every_n_days")
        .put("startDate", frequency.startDate.toString())
        .put("intervalDays", frequency.intervalDays)
    is HabitFrequency.Weekdays -> JSONObject()
        .put("type", "weekdays")
        .put("weekdays", JSONArray(frequency.weekdays.map { it.name }))
}
