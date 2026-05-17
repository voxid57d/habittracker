package com.vibecoding.habittracker.ui

import android.content.Context
import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vibecoding.habittracker.model.Book
import com.vibecoding.habittracker.model.BookStatus
import com.vibecoding.habittracker.model.Habit
import com.vibecoding.habittracker.model.HabitFrequency
import com.vibecoding.habittracker.model.SalaryEntry
import com.vibecoding.habittracker.model.readableName
import com.vibecoding.habittracker.viewmodel.TrackerViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HabitsScreen(habits: List<Habit>, viewModel: TrackerViewModel, isSoundEnabled: Boolean) {
    val context = LocalContext.current
    val today = LocalDate.now()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    val dueHabits = habits.filter { it.frequency.isDue(today) }
    val completedCount = dueHabits.count { today in it.completions }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionHeader("Today's Habits", "$completedCount of ${dueHabits.size} due today", Modifier.weight(1f))
                Button(onClick = { showAddDialog = true }) {
                    Text("Add")
                }
            }
            LinearProgressIndicator(
                progress = { if (dueHabits.isEmpty()) 0f else completedCount / dueHabits.size.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }

        items(dueHabits, key = { it.id }) { habit ->
            HabitCard(
                habit = habit,
                checked = today in habit.completions,
                onCheckedChange = { checked ->
                    val willFinishDay = checked &&
                        today !in habit.completions &&
                        dueHabits.isNotEmpty() &&
                        completedCount == dueHabits.size - 1

                    viewModel.setHabitCompleted(habit, today, checked)

                    if (isSoundEnabled) {
                        if (willFinishDay) {
                            playHabitDayCompleteSound(context)
                        } else if (checked) {
                            playHabitTaskCompleteSound(context)
                        }
                    }
                },
                onDelete = { viewModel.deleteHabit(habit) },
                onEdit = { editingHabit = habit }
            )
        }

        item {
            HabitProgressCalendar(habits = habits, today = today)
        }

        item {
            SectionHeader("Upcoming Rhythm", "Habits that are scheduled later")
        }

        items(habits.filterNot { it.frequency.isDue(today) }, key = { it.id }) { habit ->
            PlainCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(habit.title, fontWeight = FontWeight.SemiBold)
                        Text(habit.frequency.label(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row {
                        TextButton(onClick = { editingHabit = habit }) {
                            Text("Edit")
                        }
                        TextButton(onClick = { viewModel.deleteHabit(habit) }) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        HabitEditorDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, frequency ->
                viewModel.addHabit(title, frequency)
                showAddDialog = false
            }
        )
    }

    editingHabit?.let { habit ->
        HabitEditorDialog(
            habit = habit,
            onDismiss = { editingHabit = null },
            onSave = { title, frequency ->
                viewModel.updateHabit(habit, title, frequency)
                editingHabit = null
            }
        )
    }
}

private fun playHabitDayCompleteSound(context: Context) {
    playRawSound(context, "habit_day_complete")
}

private fun playHabitTaskCompleteSound(context: Context) {
    playRawSound(context, "habit_task_complete")
}

private fun playRawSound(context: Context, resourceName: String) {
    val resId = context.resources.getIdentifier(
        resourceName,
        "raw",
        context.packageName
    )
    if (resId == 0) return

    MediaPlayer.create(context, resId)?.apply {
        setOnCompletionListener { player -> player.release() }
        setOnErrorListener { player, _, _ ->
            player.release()
            true
        }
        start()
    }
}

@Composable
private fun HabitProgressCalendar(habits: List<Habit>, today: LocalDate) {
    val month = YearMonth.from(today)
    val firstDay = month.atDay(1)
    val startOffset = firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value
    val calendarStart = firstDay.minusDays(startOffset.toLong())
    val days = List(42) { calendarStart.plusDays(it.toLong()) }
    val rows = days.chunked(7)

    PlainCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Progress Calendar", fontWeight = FontWeight.Bold)
                Text(
                    "${today.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${today.year}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text("${monthCompletionPercent(month, habits, today)}%", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DayOfWeek.entries.forEach { day ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        day.name.take(1),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        rows.forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { date ->
                    HabitCalendarDay(
                        date = date,
                        month = month,
                        today = today,
                        habits = habits,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitCalendarDay(
    date: LocalDate,
    month: YearMonth,
    today: LocalDate,
    habits: List<Habit>,
    modifier: Modifier = Modifier
) {
    val isInMonth = YearMonth.from(date) == month
    val isFuture = date > today
    val dueHabits = habits.filter { it.frequency.isDue(date) }
    val completed = dueHabits.count { date in it.completions }
    val progress = if (dueHabits.isEmpty()) null else completed / dueHabits.size.toFloat()
    val isToday = date == today

    val fill = when {
        !isInMonth -> Color.Transparent
        isFuture -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        progress == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        progress >= 1f -> MaterialTheme.colorScheme.primary
        progress > 0f -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = when {
        !isInMonth -> Color.Transparent
        progress != null && progress >= 1f -> Color.White
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(fill)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(date.dayOfMonth.toString(), color = textColor, style = MaterialTheme.typography.labelMedium)
            if (isInMonth && !isFuture && progress != null) {
                Text(
                    "${(progress * 100).roundToInt()}%",
                    color = textColor,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

private fun monthCompletionPercent(month: YearMonth, habits: List<Habit>, today: LocalDate): Int {
    val completedDays = (1..month.lengthOfMonth())
        .map { month.atDay(it) }
        .filter { it <= today }
        .mapNotNull { date ->
            val dueHabits = habits.filter { it.frequency.isDue(date) }
            if (dueHabits.isEmpty()) {
                null
            } else {
                dueHabits.count { date in it.completions } / dueHabits.size.toFloat()
            }
        }

    if (completedDays.isEmpty()) return 0
    return (completedDays.average() * 100).roundToInt()
}

@Composable
private fun HabitCard(
    habit: Habit,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    PlainCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            Column(modifier = Modifier.weight(1f)) {
                Text(habit.title, fontWeight = FontWeight.SemiBold)
                Text(habit.frequency.label(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = onEdit) {
                Text("Edit")
            }
            TextButton(onClick = onDelete) {
                Text("Delete")
            }
        }
    }
}

@Composable
fun ReadingScreen(books: List<Book>, viewModel: TrackerViewModel) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingBook by remember { mutableStateOf<Book?>(null) }
    var settingCurrentBook by remember { mutableStateOf<Book?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionHeader("Reading", "Plan, active progress, and finished books", Modifier.weight(1f))
                Button(onClick = { showAddDialog = true }) {
                    Text("Add")
                }
            }
        }
        items(books, key = { it.id }) { book ->
            ReadingCard(
                book = book,
                onSetCurrent = { settingCurrentBook = book },
                onFinished = { viewModel.finishBook(book) },
                onDelete = { viewModel.deleteBook(book) },
                onEdit = { editingBook = book }
            )
        }
    }

    if (showAddDialog) {
        BookEditorDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, author, totalPages, currentPage, status, startDate ->
                viewModel.addBook(title, author, totalPages, currentPage, status, startDate)
                showAddDialog = false
            }
        )
    }

    editingBook?.let { book ->
        BookEditorDialog(
            book = book,
            onDismiss = { editingBook = null },
            onSave = { title, author, totalPages, currentPage, status, startDate ->
                viewModel.updateBook(book, title, author, totalPages, currentPage, status, startDate)
                editingBook = null
            }
        )
    }

    settingCurrentBook?.let { book ->
        CurrentPageDialog(
            book = book,
            onDismiss = { settingCurrentBook = null },
            onSave = { currentPage ->
                viewModel.setBookCurrentPage(book, currentPage)
                settingCurrentBook = null
            }
        )
    }
}

@Composable
private fun ReadingCard(
    book: Book,
    onSetCurrent: () -> Unit,
    onFinished: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    val progress = if (book.totalPages == 0) 0f else book.currentPage / book.totalPages.toFloat()
    PlainCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(book.title, fontWeight = FontWeight.Bold)
                Text(book.author, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row {
                TextButton(onClick = onEdit) {
                    Text("Edit")
                }
                TextButton(onClick = onDelete) {
                    Text("Delete")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(8.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Text("${(progress * 100).roundToInt()}% - page ${book.currentPage} of ${book.totalPages}")
        Text("Status: ${book.status.readableName()}")
        Text("Started: ${book.startDate?.format(shortDate()) ?: "Not started"}")
        Text("Finished: ${book.finishedDate?.format(shortDate()) ?: "-"}")
        if (book.status != BookStatus.FINISHED) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSetCurrent) {
                    Text("Current")
                }
                Button(onClick = onFinished) {
                    Text("Finished")
                }
            }
        }
    }
}

@Composable
fun FinanceScreen(entries: List<SalaryEntry>, viewModel: TrackerViewModel) {
    SalaryScreen(entries, viewModel)
}

@Composable
private fun SalaryScreen(entries: List<SalaryEntry>, viewModel: TrackerViewModel) {
    var showAddDialog by remember { mutableStateOf(false) }
    val total = entries.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    title = "Finance",
                    subtitle = "Track monthly income and notes",
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { showAddDialog = true }) {
                    Text("Add")
                }
            }
        }
        item {
            PlainCard {
                Text(formatSum(total), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Total tracked across ${entries.size} months", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(entries, key = { it.id }) { entry ->
            PlainCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.month, fontWeight = FontWeight.Bold)
                        Text(entry.note, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(formatSum(entry.amount), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { viewModel.deleteSalaryEntry(entry) }) {
                        Text("Delete")
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddSalaryDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { month, amount, note ->
                viewModel.addSalaryEntry(month, amount, note)
                showAddDialog = false
            }
        )
    }
}
