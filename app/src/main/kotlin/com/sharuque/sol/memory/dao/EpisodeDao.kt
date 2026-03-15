package com.sharuque.sol.memory.dao

import androidx.room.*
import com.sharuque.sol.memory.entities.Episode
import com.sharuque.sol.memory.entities.Significance
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface EpisodeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(episode: Episode)

    @Query("SELECT * FROM episodes ORDER BY date DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 20): List<Episode>

    @Query("SELECT * FROM episodes WHERE date >= :fromDate ORDER BY date DESC")
    suspend fun getSince(fromDate: LocalDate): List<Episode>

    @Query("SELECT * FROM episodes WHERE significance IN (:levels) ORDER BY date DESC LIMIT :limit")
    suspend fun getBySignificance(levels: List<String>, limit: Int): List<Episode>

    @Query("""
        SELECT * FROM episodes
        WHERE summary LIKE '%' || :query || '%'
           OR title LIKE '%' || :query || '%'
           OR tags LIKE '%' || :query || '%'
        ORDER BY date DESC
        LIMIT :limit
    """)
    suspend fun search(query: String, limit: Int = 10): List<Episode>

    @Query("SELECT * FROM episodes WHERE sourceType = :sourceType ORDER BY date DESC LIMIT :limit")
    suspend fun getBySourceType(sourceType: String, limit: Int = 20): List<Episode>

    @Query("SELECT * FROM episodes ORDER BY date DESC")
    fun observeAll(): Flow<List<Episode>>

    @Query("SELECT COUNT(*) FROM episodes")
    suspend fun count(): Int

    @Delete
    suspend fun delete(episode: Episode)
}
