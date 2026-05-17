package com.vibecoding.habittracker.data

import android.content.SharedPreferences
import com.vibecoding.habittracker.model.Book
import com.vibecoding.habittracker.model.BookStatus
import com.vibecoding.habittracker.model.Habit
import com.vibecoding.habittracker.model.HabitFrequency
import com.vibecoding.habittracker.model.SalaryEntry
import com.vibecoding.habittracker.model.TrackerState
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONObject

class TrackerRepository(
    private val dao: TrackerDao,
    private val preferences: SharedPreferences
) {
    private val habitBookState = combine(
        dao.observeHabits(),
        dao.observeHabitCompletions(),
        dao.observeBooks()
    ) { habits, completions, books ->
        HabitBookState(habits, completions, books)
    }

    val state: Flow<TrackerState> = combine(
        habitBookState,
        dao.observeSalaryEntries()
    ) { habitBooks, salaryEntries ->
        val completionsByHabit = habitBooks.completions.groupBy { it.habitId }
        TrackerState(
            habits = habitBooks.habits.map { it.toModel(completionsByHabit[it.id].orEmpty()) },
            books = habitBooks.books.map { it.toModel() },
            salaryEntries = salaryEntries.toMergedSalaryModels()
        )
    }

    suspend fun seedIfEmpty() {
        if (preferences.getBoolean(SEED_COMPLETED_KEY, false)) return

        if (dao.totalTrackedItemCount() > 0) {
            preferences.edit().putBoolean(SEED_COMPLETED_KEY, true).apply()
            return
        }

        val today = LocalDate.now()
        dao.insertHabit(HabitEntity(title = "Morning walk", frequencyType = "daily", startDate = null, intervalDays = null, weekdays = null))
        dao.insertHabit(HabitEntity(title = "Deep work block", frequencyType = "every_n_days", startDate = today.minusDays(2), intervalDays = 2, weekdays = null))
        dao.insertHabit(HabitEntity(title = "Language practice", frequencyType = "weekdays", startDate = null, intervalDays = null, weekdays = "MONDAY,WEDNESDAY,FRIDAY"))
        dao.insertHabit(HabitEntity(title = "Stretching", frequencyType = "every_n_days", startDate = today.minusDays(1), intervalDays = 3, weekdays = null))

        dao.insertBook(BookEntity(title = "Atomic Habits", author = "James Clear", totalPages = 320, currentPage = 184, startDate = today.minusDays(12), finishedDate = null, status = BookStatus.READING))
        dao.insertBook(BookEntity(title = "Deep Work", author = "Cal Newport", totalPages = 296, currentPage = 296, startDate = today.minusMonths(1), finishedDate = today.minusDays(2), status = BookStatus.FINISHED))
        dao.insertBook(BookEntity(title = "The Psychology of Money", author = "Morgan Housel", totalPages = 256, currentPage = 0, startDate = null, finishedDate = null, status = BookStatus.TO_READ))

        dao.insertSkill(SkillEntity(name = "Android Compose", level = 42, focus = "Build one useful screen every week"))
        dao.insertSkill(SkillEntity(name = "English speaking", level = 68, focus = "Daily recording and review"))
        dao.insertSkill(SkillEntity(name = "Data analysis", level = 25, focus = "Salary and finance dashboards"))

        dao.insertBodyFatEntry(BodyFatEntryEntity(date = today.minusWeeks(3), percent = 21.5))
        dao.insertBodyFatEntry(BodyFatEntryEntity(date = today.minusWeeks(2), percent = 21.1))
        dao.insertBodyFatEntry(BodyFatEntryEntity(date = today.minusWeeks(1), percent = 20.8))
        dao.insertBodyFatEntry(BodyFatEntryEntity(date = today, percent = 20.4))

        dao.insertSalaryEntry(SalaryEntryEntity(month = "February ${today.year}", amount = 2200, note = "Base"))
        dao.insertSalaryEntry(SalaryEntryEntity(month = "March ${today.year}", amount = 2450, note = "Base plus bonus"))
        dao.insertSalaryEntry(SalaryEntryEntity(month = "April ${today.year}", amount = 2450, note = "Stable"))
        dao.insertSalaryEntry(SalaryEntryEntity(month = "May ${today.year}", amount = 2600, note = "Raise"))

        preferences.edit().putBoolean(SEED_COMPLETED_KEY, true).apply()
    }

    suspend fun addHabit(title: String, frequency: HabitFrequency) {
        dao.insertHabit(frequency.toEntity(title))
    }

    suspend fun updateHabit(habit: Habit, title: String, frequency: HabitFrequency) {
        dao.updateHabit(frequency.toEntity(title).copy(id = habit.id))
    }

    suspend fun deleteHabit(habit: Habit) {
        dao.deleteHabit(habit.toEntity())
    }

    suspend fun setHabitCompleted(habit: Habit, date: LocalDate, completed: Boolean) {
        if (completed) {
            dao.insertCompletion(HabitCompletionEntity(habit.id, date))
        } else {
            dao.deleteCompletion(habit.id, date)
        }
    }

    suspend fun addBook(title: String, author: String, totalPages: Int, currentPage: Int, status: BookStatus, startDate: LocalDate?) {
        val normalizedPage = currentPage.coerceIn(0, totalPages)
        val finished = status == BookStatus.FINISHED || normalizedPage >= totalPages
        dao.insertBook(
            BookEntity(
                title = title,
                author = author,
                totalPages = totalPages,
                currentPage = normalizedPage,
                startDate = startDate ?: if (normalizedPage > 0 || status == BookStatus.READING || finished) LocalDate.now() else null,
                finishedDate = if (finished) LocalDate.now() else null,
                status = if (finished) BookStatus.FINISHED else status
            )
        )
    }

    suspend fun updateBook(book: Book, title: String, author: String, totalPages: Int, currentPage: Int, status: BookStatus, startDate: LocalDate? = book.startDate) {
        val normalizedPage = currentPage.coerceIn(0, totalPages)
        val finished = status == BookStatus.FINISHED || normalizedPage >= totalPages
        dao.updateBook(
            BookEntity(
                id = book.id,
                title = title,
                author = author,
                totalPages = totalPages,
                currentPage = normalizedPage,
                startDate = startDate ?: if (normalizedPage > 0 || status == BookStatus.READING || finished) LocalDate.now() else null,
                finishedDate = if (finished) book.finishedDate ?: LocalDate.now() else null,
                status = if (finished) BookStatus.FINISHED else status
            )
        )
    }

    suspend fun addBookPages(book: Book, pages: Int) {
        val nextPage = (book.currentPage + pages).coerceAtMost(book.totalPages)
        updateBook(book, book.title, book.author, book.totalPages, nextPage, if (nextPage >= book.totalPages) BookStatus.FINISHED else BookStatus.READING)
    }

    suspend fun setBookCurrentPage(book: Book, currentPage: Int) {
        val normalizedPage = currentPage.coerceIn(0, book.totalPages)
        updateBook(
            book = book,
            title = book.title,
            author = book.author,
            totalPages = book.totalPages,
            currentPage = normalizedPage,
            status = if (normalizedPage >= book.totalPages) BookStatus.FINISHED else BookStatus.READING
        )
    }

    suspend fun finishBook(book: Book) {
        updateBook(
            book = book,
            title = book.title,
            author = book.author,
            totalPages = book.totalPages,
            currentPage = book.totalPages,
            status = BookStatus.FINISHED
        )
    }

    suspend fun deleteBook(book: Book) {
        dao.deleteBook(book.toEntity())
    }

    suspend fun addSalaryEntry(month: String, amount: Int, note: String) {
        val existing = dao.salaryEntriesForMonth(month)
        if (existing.isEmpty()) {
            dao.insertSalaryEntry(SalaryEntryEntity(month = month, amount = amount, note = note))
            return
        }

        val mergedAmount = existing.sumOf { it.amount } + amount
        val mergedNote = (existing.map { it.note } + note)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" | ")

        dao.deleteSalaryEntriesForMonth(month)
        dao.insertSalaryEntry(SalaryEntryEntity(month = month, amount = mergedAmount, note = mergedNote))
    }

    suspend fun deleteSalaryEntry(entry: SalaryEntry) {
        dao.deleteSalaryEntriesForMonth(entry.month)
    }

    suspend fun replaceFromBackup(jsonText: String) {
        val backup = JSONObject(jsonText)
        val habits = backup.optJSONArray("habits")?.toList { item ->
            val json = item as JSONObject
            json.toHabitEntity()
        }.orEmpty()
        val completions = backup.optJSONArray("habits")?.toList { item ->
            val json = item as JSONObject
            val habitId = json.getInt("id")
            json.optJSONArray("completions")?.toList { date ->
                HabitCompletionEntity(habitId = habitId, date = LocalDate.parse(date as String))
            }.orEmpty()
        }.orEmpty().flatten()
        val books = backup.optJSONArray("books")?.toList { item ->
            val json = item as JSONObject
            json.toBookEntity()
        }.orEmpty()
        val salaryEntries = backup.optJSONArray("salaryEntries")?.toList { item ->
            val json = item as JSONObject
            SalaryEntryEntity(
                id = json.optInt("id", 0),
                month = json.getString("month"),
                amount = json.getInt("amount"),
                note = json.optString("note")
            )
        }.orEmpty()

        dao.clearHabitCompletions()
        dao.clearHabits()
        dao.clearBooks()
        dao.clearSalaryEntries()

        if (habits.isNotEmpty()) dao.insertHabits(habits)
        if (completions.isNotEmpty()) dao.insertCompletions(completions)
        if (books.isNotEmpty()) dao.insertBooks(books)
        if (salaryEntries.isNotEmpty()) dao.insertSalaryEntries(salaryEntries)
        preferences.edit().putBoolean(SEED_COMPLETED_KEY, true).apply()
    }
}

private const val SEED_COMPLETED_KEY = "seed_completed"

private data class HabitBookState(
    val habits: List<HabitEntity>,
    val completions: List<HabitCompletionEntity>,
    val books: List<BookEntity>
)

private fun HabitEntity.toModel(completions: List<HabitCompletionEntity>): Habit = Habit(
    id = id,
    title = title,
    frequency = when (frequencyType) {
        "every_n_days" -> HabitFrequency.EveryNDays(startDate ?: LocalDate.now(), intervalDays ?: 2)
        "weekdays" -> HabitFrequency.Weekdays(
            weekdays = weekdays
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.map { DayOfWeek.valueOf(it) }
                ?.toSet()
                .orEmpty()
        )
        else -> HabitFrequency.Daily
    },
    completions = completions.map { it.date }.toSet()
)

private fun Habit.toEntity(): HabitEntity = frequency.toEntity(title).copy(id = id)

private fun HabitFrequency.toEntity(title: String): HabitEntity = when (this) {
    HabitFrequency.Daily -> HabitEntity(title = title, frequencyType = "daily", startDate = null, intervalDays = null, weekdays = null)
    is HabitFrequency.EveryNDays -> HabitEntity(title = title, frequencyType = "every_n_days", startDate = startDate, intervalDays = intervalDays, weekdays = null)
    is HabitFrequency.Weekdays -> HabitEntity(title = title, frequencyType = "weekdays", startDate = null, intervalDays = null, weekdays = weekdays.joinToString(",") { it.name })
}

private fun BookEntity.toModel(): Book = Book(id, title, author, totalPages, currentPage, startDate, finishedDate, status)

private fun Book.toEntity(): BookEntity = BookEntity(id, title, author, totalPages, currentPage, startDate, finishedDate, status)

private fun List<SalaryEntryEntity>.toMergedSalaryModels(): List<SalaryEntry> = groupBy { it.month }
    .map { (month, entries) ->
        SalaryEntry(
            id = entries.minOf { it.id },
            month = month,
            amount = entries.sumOf { it.amount },
            note = entries.map { it.note }
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" | ")
        )
    }
    .sortedWith(compareBy({ salarySortYear(it.month) }, { salarySortMonth(it.month) }, { it.month }))

private fun salarySortYear(month: String): Int = month.substringAfterLast(" ", "0").toIntOrNull() ?: 0

private fun salarySortMonth(month: String): Int {
    val name = month.substringBefore(" ")
    return java.time.Month.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }?.value ?: 0
}

private fun JSONObject.toHabitEntity(): HabitEntity {
    val frequency = getJSONObject("frequency")
    return when (frequency.optString("type")) {
        "every_n_days" -> HabitEntity(
            id = optInt("id", 0),
            title = getString("title"),
            frequencyType = "every_n_days",
            startDate = LocalDate.parse(frequency.getString("startDate")),
            intervalDays = frequency.optLong("intervalDays", 2),
            weekdays = null
        )
        "weekdays" -> HabitEntity(
            id = optInt("id", 0),
            title = getString("title"),
            frequencyType = "weekdays",
            startDate = null,
            intervalDays = null,
            weekdays = frequency.optJSONArray("weekdays")
                ?.toList { it as String }
                ?.joinToString(",")
        )
        else -> HabitEntity(
            id = optInt("id", 0),
            title = getString("title"),
            frequencyType = "daily",
            startDate = null,
            intervalDays = null,
            weekdays = null
        )
    }
}

private fun JSONObject.toBookEntity(): BookEntity = BookEntity(
    id = optInt("id", 0),
    title = getString("title"),
    author = optString("author"),
    totalPages = getInt("totalPages"),
    currentPage = optInt("currentPage"),
    startDate = optNullableDate("startDate"),
    finishedDate = optNullableDate("finishedDate"),
    status = runCatching { BookStatus.valueOf(getString("status")) }.getOrDefault(BookStatus.TO_READ)
)

private fun JSONObject.optNullableDate(key: String): LocalDate? {
    val value = optString(key, "")
    return if (value.isBlank() || value == "null") null else LocalDate.parse(value)
}

private fun <T> org.json.JSONArray.toList(transform: (Any) -> T): List<T> =
    List(length()) { index -> transform(get(index)) }
