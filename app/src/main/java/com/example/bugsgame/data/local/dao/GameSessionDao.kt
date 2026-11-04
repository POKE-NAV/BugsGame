package com.example.bugsgame.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.bugsgame.data.local.entity.GameSessionEntity
import com.example.bugsgame.data.local.entity.RecordRow
import kotlinx.coroutines.flow.Flow

@Dao
interface GameSessionDao {

    @Insert
    suspend fun insert(session: GameSessionEntity): Long

    @Update
    suspend fun update(session: GameSessionEntity)

    @Query(
        """
        SELECT * FROM game_sessions
        WHERE playerId = :playerId AND difficulty = :difficulty
        LIMIT 1
        """
    )
    suspend fun findBestSession(playerId: Long, difficulty: String): GameSessionEntity?

    @Transaction
    suspend fun saveBestSession(session: GameSessionEntity) {
        val existing = findBestSession(session.playerId, session.difficulty)

        when {
            existing == null -> insert(session)
            session.score > existing.score -> update(session.copy(id = existing.id))
        }
    }

    @Query(
        """
        SELECT s.id, p.fio AS playerName, s.score, s.hits, s.misses,
               s.difficulty, s.durationSeconds, s.finishedAtEpochMillis
        FROM game_sessions s
        JOIN players p ON p.id = s.playerId
        ORDER BY s.score DESC, s.finishedAtEpochMillis DESC, s.id DESC
        """
    )
    fun observeBest(): Flow<List<RecordRow>>

    @Query(
        """
        SELECT s.id, p.fio AS playerName, s.score, s.hits, s.misses,
               s.difficulty, s.durationSeconds, s.finishedAtEpochMillis
        FROM game_sessions s
        JOIN players p ON p.id = s.playerId
        WHERE (:playerId IS NULL OR s.playerId = :playerId)
          AND (:difficulty IS NULL OR s.difficulty = :difficulty)
        ORDER BY s.score DESC, s.finishedAtEpochMillis DESC, s.id DESC
        """
    )
    fun observeBestFiltered(playerId: Long?, difficulty: String?): Flow<List<RecordRow>>
}
