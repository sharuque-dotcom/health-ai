package com.sharuque.sol.memory.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.time.LocalDate

@Entity(tableName = "facts")
@TypeConverters(FactConverters::class)
data class Fact(
    @PrimaryKey val id: String,
    val key: String,                      // e.g. "cognitive_peak_time"
    val value: String,                    // e.g. "10am-12pm"
    val confidence: Float,                // 0.0-1.0
    val sources: List<String>,            // episode IDs, conversation IDs
    val firstObserved: LocalDate,
    val lastConfirmed: LocalDate,
    val category: FactCategory,
    val isRetracted: Boolean = false
)

enum class FactCategory {
    HEALTH, BEHAVIOR, PREFERENCE, GOAL, RELATIONSHIP, SUPPLEMENT, GENETIC
}

class FactConverters {
    @TypeConverter
    fun fromSources(sources: List<String>): String = sources.joinToString("|")

    @TypeConverter
    fun toSources(value: String): List<String> =
        if (value.isEmpty()) emptyList() else value.split("|")

    @TypeConverter
    fun fromDate(date: LocalDate): String = date.toString()

    @TypeConverter
    fun toDate(value: String): LocalDate = LocalDate.parse(value)

    @TypeConverter
    fun fromCategory(cat: FactCategory): String = cat.name

    @TypeConverter
    fun toCategory(value: String): FactCategory = FactCategory.valueOf(value)
}
