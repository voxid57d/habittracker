package com.vibecoding.habittracker.data

import androidx.room.TypeConverter
import com.vibecoding.habittracker.model.BookStatus
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun fromDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toDate(value: String?): LocalDate? = value?.takeIf { it.isNotBlank() }?.let(LocalDate::parse)

    @TypeConverter
    fun fromBookStatus(value: BookStatus): String = value.name

    @TypeConverter
    fun toBookStatus(value: String): BookStatus = runCatching {
        BookStatus.valueOf(value)
    }.getOrDefault(BookStatus.TO_READ)
}
