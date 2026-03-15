package com.sharuque.sol.memory.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.time.LocalDate

@Entity(tableName = "episodes")
@TypeConverters(EpisodeConverters::class)
data class Episode(
    @PrimaryKey val id: String,
    val date: LocalDate,
    val title: String,
    val summary: String,
    val significance: Significance,
    val tags: List<String>,
    val healthContext: String? = null,    // JSON snapshot of health at time
    val sourceType: EpisodeSource,
    val sourceId: String? = null,         // conversation ID, journal ID etc.
    val createdAt: Long = System.currentTimeMillis()
)

enum class Significance { LOW, MEDIUM, HIGH, MILESTONE }

enum class EpisodeSource { JOURNAL, CONVERSATION, HEALTH_EVENT, HABIT_MILESTONE, EXPERIMENT }

class EpisodeConverters {
    @TypeConverter
    fun fromTags(tags: List<String>): String = tags.joinToString(",")

    @TypeConverter
    fun toTags(value: String): List<String> =
        if (value.isEmpty()) emptyList() else value.split(",")

    @TypeConverter
    fun fromDate(date: LocalDate): String = date.toString()

    @TypeConverter
    fun toDate(value: String): LocalDate = LocalDate.parse(value)

    @TypeConverter
    fun fromSignificance(sig: Significance): String = sig.name

    @TypeConverter
    fun toSignificance(value: String): Significance = Significance.valueOf(value)

    @TypeConverter
    fun fromSource(source: EpisodeSource): String = source.name

    @TypeConverter
    fun toSource(value: String): EpisodeSource = EpisodeSource.valueOf(value)
}
