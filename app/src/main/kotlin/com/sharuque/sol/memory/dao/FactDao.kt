package com.sharuque.sol.memory.dao

import androidx.room.*
import com.sharuque.sol.memory.entities.Fact
import com.sharuque.sol.memory.entities.FactCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface FactDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(fact: Fact)

    @Update
    suspend fun update(fact: Fact)

    @Query("SELECT * FROM facts WHERE isRetracted = 0 ORDER BY confidence DESC")
    suspend fun getAllActive(): List<Fact>

    @Query("SELECT * FROM facts WHERE key = :key AND isRetracted = 0 LIMIT 1")
    suspend fun getByKey(key: String): Fact?

    @Query("SELECT * FROM facts WHERE category = :category AND isRetracted = 0 ORDER BY confidence DESC")
    suspend fun getByCategory(category: String): List<Fact>

    @Query("""
        SELECT * FROM facts
        WHERE (key LIKE '%' || :query || '%' OR value LIKE '%' || :query || '%')
          AND isRetracted = 0
        ORDER BY confidence DESC
        LIMIT :limit
    """)
    suspend fun search(query: String, limit: Int = 10): List<Fact>

    @Query("SELECT * FROM facts WHERE confidence >= :minConfidence AND isRetracted = 0 ORDER BY confidence DESC")
    suspend fun getHighConfidence(minConfidence: Float = 0.7f): List<Fact>

    @Query("SELECT * FROM facts ORDER BY confidence DESC")
    fun observeAll(): Flow<List<Fact>>

    @Query("UPDATE facts SET confidence = :confidence, lastConfirmed = :date WHERE id = :id")
    suspend fun updateConfidence(id: String, confidence: Float, date: String)
}
