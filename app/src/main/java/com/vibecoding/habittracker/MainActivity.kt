package com.vibecoding.habittracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.vibecoding.habittracker.data.AppDatabase
import com.vibecoding.habittracker.data.TrackerRepository
import com.vibecoding.habittracker.ui.HabitTrackerApp
import com.vibecoding.habittracker.viewmodel.TrackerViewModel
import com.vibecoding.habittracker.viewmodel.TrackerViewModelFactory

class MainActivity : ComponentActivity() {
    private val viewModel: TrackerViewModel by viewModels {
        TrackerViewModelFactory(
            TrackerRepository(
                dao = AppDatabase.get(applicationContext).trackerDao(),
                preferences = getSharedPreferences("habit_tracker_meta", MODE_PRIVATE)
            )
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HabitTrackerApp(viewModel)
        }
    }
}
