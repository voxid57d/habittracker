package com.vibecoding.habittracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vibecoding.habittracker.data.TrackerRepository
import com.vibecoding.habittracker.model.Book
import com.vibecoding.habittracker.model.BookStatus
import com.vibecoding.habittracker.model.Habit
import com.vibecoding.habittracker.model.HabitFrequency
import com.vibecoding.habittracker.model.SalaryEntry
import com.vibecoding.habittracker.model.TrackerState
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrackerViewModel(private val repository: TrackerRepository) : ViewModel() {
    val state: StateFlow<TrackerState> = repository.state.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrackerState()
    )

    init {
        viewModelScope.launch {
            repository.seedIfEmpty()
        }
    }

    fun addHabit(title: String, frequency: HabitFrequency) = launchWrite {
        repository.addHabit(title, frequency)
    }

    fun updateHabit(habit: Habit, title: String, frequency: HabitFrequency) = launchWrite {
        repository.updateHabit(habit, title, frequency)
    }

    fun deleteHabit(habit: Habit) = launchWrite {
        repository.deleteHabit(habit)
    }

    fun setHabitCompleted(habit: Habit, date: LocalDate, completed: Boolean) = launchWrite {
        repository.setHabitCompleted(habit, date, completed)
    }

    fun addBook(title: String, author: String, totalPages: Int, currentPage: Int, status: BookStatus, startDate: LocalDate?) = launchWrite {
        repository.addBook(title, author, totalPages, currentPage, status, startDate)
    }

    fun updateBook(book: Book, title: String, author: String, totalPages: Int, currentPage: Int, status: BookStatus, startDate: LocalDate?) = launchWrite {
        repository.updateBook(book, title, author, totalPages, currentPage, status, startDate)
    }

    fun addBookPages(book: Book, pages: Int) = launchWrite {
        repository.addBookPages(book, pages)
    }

    fun setBookCurrentPage(book: Book, currentPage: Int) = launchWrite {
        repository.setBookCurrentPage(book, currentPage)
    }

    fun finishBook(book: Book) = launchWrite {
        repository.finishBook(book)
    }

    fun deleteBook(book: Book) = launchWrite {
        repository.deleteBook(book)
    }

    fun addSalaryEntry(month: String, amount: Int, note: String) = launchWrite {
        repository.addSalaryEntry(month, amount, note)
    }

    fun deleteSalaryEntry(entry: SalaryEntry) = launchWrite {
        repository.deleteSalaryEntry(entry)
    }

    fun replaceFromBackup(jsonText: String) = launchWrite {
        repository.replaceFromBackup(jsonText)
    }

    private fun launchWrite(block: suspend () -> Unit) {
        viewModelScope.launch {
            block()
        }
    }
}

class TrackerViewModelFactory(private val repository: TrackerRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TrackerViewModel::class.java)) {
            return TrackerViewModel(repository) as T
        }
        error("Unknown ViewModel class: ${modelClass.name}")
    }
}
