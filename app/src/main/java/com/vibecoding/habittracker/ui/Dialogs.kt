package com.vibecoding.habittracker.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vibecoding.habittracker.model.Book
import com.vibecoding.habittracker.model.BookStatus
import com.vibecoding.habittracker.model.Habit
import com.vibecoding.habittracker.model.HabitFrequency
import com.vibecoding.habittracker.model.readableName
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitEditorDialog(
    habit: Habit? = null,
    onDismiss: () -> Unit,
    onSave: (String, HabitFrequency) -> Unit
) {
    var title by remember(habit) { mutableStateOf(habit?.title.orEmpty()) }
    var selectedDays by remember(habit) {
        mutableStateOf(habit?.frequency?.selectedWeekdays() ?: emptySet())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (habit == null) "Add Habit" else "Edit Habit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Habit name") }, singleLine = true)
                Text("Appears on", fontWeight = FontWeight.SemiBold)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DayOfWeek.entries.forEach { day ->
                        FilterChip(
                            selected = day in selectedDays,
                            onClick = {
                                selectedDays = if (day in selectedDays) {
                                    selectedDays - day
                                } else {
                                    selectedDays + day
                                }
                            },
                            label = { Text(day.name.take(3).lowercase().replaceFirstChar(Char::uppercase)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && selectedDays.isNotEmpty(),
                onClick = {
                    val frequency = if (selectedDays.size == DayOfWeek.entries.size) {
                        HabitFrequency.Daily
                    } else {
                        HabitFrequency.Weekdays(selectedDays)
                    }
                    onSave(title.trim(), frequency)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun BookEditorDialog(
    book: Book? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int, BookStatus, LocalDate?) -> Unit
) {
    val context = LocalContext.current
    var title by remember(book) { mutableStateOf(book?.title.orEmpty()) }
    var author by remember(book) { mutableStateOf(book?.author.orEmpty()) }
    var pages by remember(book) { mutableStateOf(book?.totalPages?.takeIf { it > 0 }?.toString().orEmpty()) }
    var currentPage by remember(book) { mutableStateOf(book?.currentPage?.takeIf { it > 0 }?.toString().orEmpty()) }
    var startDate by remember(book) { mutableStateOf(book?.startDate) }
    var status by remember(book) { mutableStateOf(book?.status ?: BookStatus.TO_READ) }
    val totalPages = pages.toIntOrNull() ?: 0
    val current = (currentPage.toIntOrNull() ?: 0).coerceIn(0, totalPages.coerceAtLeast(0))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (book == null) "Add Book" else "Edit Book") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, singleLine = true)
                OutlinedTextField(
                    value = pages,
                    onValueChange = { pages = it.filter(Char::isDigit) },
                    label = { Text("Total pages") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = currentPage,
                    onValueChange = { currentPage = it.filter(Char::isDigit) },
                    label = { Text("Current page") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Starting date", fontWeight = FontWeight.SemiBold)
                        Text(startDate?.format(shortDate()) ?: "Not set")
                    }
                    TextButton(
                        onClick = {
                            val initial = startDate ?: LocalDate.now()
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    startDate = LocalDate.of(year, month + 1, day)
                                },
                                initial.year,
                                initial.monthValue - 1,
                                initial.dayOfMonth
                            ).show()
                        }
                    ) {
                        Text("Choose")
                    }
                    if (startDate != null) {
                        TextButton(onClick = { startDate = null }) {
                            Text("Clear")
                        }
                    }
                }
                BookStatus.entries.forEach { item ->
                    RadioRow(item.readableName(), status == item) { status = item }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && totalPages > 0,
                onClick = { onSave(title.trim(), author.trim(), totalPages, current, status, startDate) }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CurrentPageDialog(
    book: Book,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var currentPage by remember(book) { mutableStateOf(book.currentPage.takeIf { it > 0 }?.toString().orEmpty()) }
    val value = currentPage.toIntOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Current Page") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(book.title, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = currentPage,
                    onValueChange = { currentPage = it.filter(Char::isDigit) },
                    label = { Text("Current page") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Text("Total pages: ${book.totalPages}")
            }
        },
        confirmButton = {
            TextButton(
                enabled = value != null && value in 0..book.totalPages,
                onClick = { onSave(value ?: 0) }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddSkillDialog(onDismiss: () -> Unit, onAdd: (String, String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var focus by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("") }
    val normalizedLevel = (level.toIntOrNull() ?: 0).coerceIn(0, 100)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Skill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Skill") }, singleLine = true)
                OutlinedTextField(value = focus, onValueChange = { focus = it }, label = { Text("Focus") })
                OutlinedTextField(
                    value = level,
                    onValueChange = { level = it.filter(Char::isDigit).take(3) },
                    label = { Text("Level 0-100") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onAdd(name.trim(), focus.trim(), normalizedLevel) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddBodyFatDialog(onDismiss: () -> Unit, onAdd: (Double) -> Unit) {
    var percent by remember { mutableStateOf("") }
    val value = percent.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Body Fat") },
        text = {
            OutlinedTextField(
                value = percent,
                onValueChange = { percent = it.filter { char -> char.isDigit() || char == '.' } },
                label = { Text("Percent today") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        },
        confirmButton = {
            TextButton(enabled = value != null, onClick = { onAdd(value ?: 0.0) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddSalaryDialog(onDismiss: () -> Unit, onAdd: (String, Int, String) -> Unit) {
    val now = remember { YearMonth.now() }
    var selectedMonth by remember { mutableStateOf(now.month) }
    var selectedYear by remember { mutableStateOf(now.year) }
    var amountDigits by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val value = amountDigits.toIntOrNull() ?: 0
    val monthLabel = remember(selectedMonth, selectedYear) {
        "${selectedMonth.getDisplayName(TextStyle.FULL, Locale.getDefault())} $selectedYear"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Salary") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Month", fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { selectedYear -= 1 }) {
                        Text("-")
                    }
                    Text(selectedYear.toString(), fontWeight = FontWeight.Bold)
                    TextButton(onClick = { selectedYear += 1 }) {
                        Text("+")
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Month.entries.forEach { month ->
                        FilterChip(
                            selected = selectedMonth == month,
                            onClick = { selectedMonth = month },
                            label = {
                                Text(month.getDisplayName(TextStyle.SHORT, Locale.getDefault()))
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = formatGroupedDigits(amountDigits),
                    onValueChange = { amountDigits = parseGroupedDigits(it) },
                    label = { Text("Amount") },
                    suffix = { Text("SUM") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") })
            }
        },
        confirmButton = {
            TextButton(enabled = value > 0, onClick = { onAdd(monthLabel, value, note.trim()) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(label)
    }
}

private fun HabitFrequency.selectedWeekdays(): Set<DayOfWeek> = when (this) {
    HabitFrequency.Daily -> DayOfWeek.entries.toSet()
    is HabitFrequency.Weekdays -> weekdays
    is HabitFrequency.EveryNDays -> setOf(startDate.dayOfWeek)
}
