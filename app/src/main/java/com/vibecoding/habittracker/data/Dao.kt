package com.vibecoding.habittracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TrackerDao {
    @Query("SELECT * FROM habits ORDER BY id")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_completions")
    fun observeHabitCompletions(): Flow<List<HabitCompletionEntity>>

    @Insert
    suspend fun insertHabit(habit: HabitEntity)

    @Insert
    suspend fun insertHabits(habits: List<HabitEntity>)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletion(completion: HabitCompletionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletions(completions: List<HabitCompletionEntity>)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND date = :date")
    suspend fun deleteCompletion(habitId: Int, date: LocalDate)

    @Query("SELECT * FROM books ORDER BY id")
    fun observeBooks(): Flow<List<BookEntity>>

    @Insert
    suspend fun insertBook(book: BookEntity)

    @Insert
    suspend fun insertBooks(books: List<BookEntity>)

    @Update
    suspend fun updateBook(book: BookEntity)

    @Delete
    suspend fun deleteBook(book: BookEntity)

    @Query("SELECT * FROM skills ORDER BY id")
    fun observeSkills(): Flow<List<SkillEntity>>

    @Insert
    suspend fun insertSkill(skill: SkillEntity)

    @Delete
    suspend fun deleteSkill(skill: SkillEntity)

    @Query("SELECT * FROM body_fat_entries ORDER BY date")
    fun observeBodyFatEntries(): Flow<List<BodyFatEntryEntity>>

    @Insert
    suspend fun insertBodyFatEntry(entry: BodyFatEntryEntity)

    @Delete
    suspend fun deleteBodyFatEntry(entry: BodyFatEntryEntity)

    @Query("SELECT * FROM salary_entries ORDER BY id")
    fun observeSalaryEntries(): Flow<List<SalaryEntryEntity>>

    @Insert
    suspend fun insertSalaryEntry(entry: SalaryEntryEntity)

    @Insert
    suspend fun insertSalaryEntries(entries: List<SalaryEntryEntity>)

    @Query("SELECT * FROM salary_entries WHERE month = :month")
    suspend fun salaryEntriesForMonth(month: String): List<SalaryEntryEntity>

    @Query("DELETE FROM salary_entries WHERE month = :month")
    suspend fun deleteSalaryEntriesForMonth(month: String)

    @Query("DELETE FROM habit_completions")
    suspend fun clearHabitCompletions()

    @Query("DELETE FROM habits")
    suspend fun clearHabits()

    @Query("DELETE FROM books")
    suspend fun clearBooks()

    @Query("DELETE FROM salary_entries")
    suspend fun clearSalaryEntries()

    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM habits) +
            (SELECT COUNT(*) FROM books) +
            (SELECT COUNT(*) FROM skills) +
            (SELECT COUNT(*) FROM body_fat_entries) +
            (SELECT COUNT(*) FROM salary_entries)
        """
    )
    suspend fun totalTrackedItemCount(): Int
}
