package com.vibecoding.habittracker.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class MainSection(val label: String) {
    Habits("Habits"),
    Reading("Reading"),
    Finance("Finance")
}

enum class BookStatus {
    TO_READ,
    READING,
    FINISHED
}

sealed interface HabitFrequency {
    fun isDue(date: LocalDate): Boolean
    fun label(): String

    data object Daily : HabitFrequency {
        override fun isDue(date: LocalDate) = true
        override fun label() = "Every day"
    }

    data class EveryNDays(val startDate: LocalDate, val intervalDays: Long) : HabitFrequency {
        override fun isDue(date: LocalDate): Boolean {
            val days = ChronoUnit.DAYS.between(startDate, date)
            return days >= 0 && days % intervalDays == 0L
        }

        override fun label() = when (intervalDays) {
            1L -> "Every day"
            2L -> "Alternate days"
            else -> "Every $intervalDays days"
        }
    }

    data class Weekdays(val weekdays: Set<DayOfWeek>) : HabitFrequency {
        override fun isDue(date: LocalDate) = date.dayOfWeek in weekdays
        override fun label() = weekdays.joinToString(", ") {
            it.name.take(3).lowercase().replaceFirstChar(Char::uppercase)
        }
    }
}

data class Habit(
    val id: Int,
    val title: String,
    val frequency: HabitFrequency,
    val completions: Set<LocalDate> = emptySet()
)

data class Book(
    val id: Int,
    val title: String,
    val author: String,
    val totalPages: Int,
    val currentPage: Int,
    val startDate: LocalDate?,
    val finishedDate: LocalDate?,
    val status: BookStatus
)

data class Skill(val id: Int, val name: String, val level: Int, val focus: String)
data class BodyFatEntry(val id: Int, val date: LocalDate, val percent: Double)
data class SalaryEntry(val id: Int, val month: String, val amount: Int, val note: String)

data class TrackerState(
    val habits: List<Habit> = emptyList(),
    val books: List<Book> = emptyList(),
    val skills: List<Skill> = emptyList(),
    val bodyFatEntries: List<BodyFatEntry> = emptyList(),
    val salaryEntries: List<SalaryEntry> = emptyList()
)

fun BookStatus.readableName(): String = when (this) {
    BookStatus.TO_READ -> "To read"
    BookStatus.READING -> "Reading"
    BookStatus.FINISHED -> "Finished"
}

fun HabitFrequency.toOption(): Long = when (this) {
    HabitFrequency.Daily -> 1L
    is HabitFrequency.EveryNDays -> intervalDays
    is HabitFrequency.Weekdays -> 7L
}
