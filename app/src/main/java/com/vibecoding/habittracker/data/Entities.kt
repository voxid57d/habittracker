package com.vibecoding.habittracker.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.vibecoding.habittracker.model.BookStatus
import java.time.LocalDate

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val frequencyType: String,
    val startDate: LocalDate?,
    val intervalDays: Long?,
    val weekdays: String?
)

@Entity(
    tableName = "habit_completions",
    primaryKeys = ["habitId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("habitId")]
)
data class HabitCompletionEntity(
    val habitId: Int,
    val date: LocalDate
)

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val author: String,
    val totalPages: Int,
    val currentPage: Int,
    val startDate: LocalDate?,
    val finishedDate: LocalDate?,
    val status: BookStatus
)

@Entity(tableName = "skills")
data class SkillEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val level: Int,
    val focus: String
)

@Entity(tableName = "body_fat_entries")
data class BodyFatEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: LocalDate,
    val percent: Double
)

@Entity(tableName = "salary_entries")
data class SalaryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val month: String,
    val amount: Int,
    val note: String
)
