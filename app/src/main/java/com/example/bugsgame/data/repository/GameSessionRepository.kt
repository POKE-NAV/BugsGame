package com.example.bugsgame.data.repository

import com.example.bugsgame.data.local.dao.GameSessionDao
import com.example.bugsgame.data.local.entity.GameSessionEntity
import com.example.bugsgame.data.mapper.toDomain
import com.example.bugsgame.model.Difficulty
import com.example.bugsgame.model.GameSettings
import com.example.bugsgame.model.Player
import com.example.bugsgame.model.ScoreRecord
import com.example.bugsgame.model.game.RoundStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameSessionRepository(
    private val dao: GameSessionDao,
) {
    /**
     * Рекорды всегда идут по убыванию очков.
     * Один игрок имеет не более одной записи на каждую сложность.
     */
    fun observeRecords(
        playerId: Long?,
        difficulty: Difficulty?,
    ): Flow<List<ScoreRecord>> {
        val rows = if (playerId != null || difficulty != null) {
            dao.observeBestFiltered(playerId, difficulty?.name)
        } else {
            dao.observeBest()
        }

        return rows.map { list -> list.map { it.toDomain() } }
    }

    suspend fun saveFinishedRound(
        player: Player,
        stats: RoundStats,
        settings: GameSettings,
        durationSeconds: Int,
    ) {
        dao.saveBestSession(
            GameSessionEntity(
                playerId = player.id,
                score = stats.score,
                hits = stats.hits,
                misses = stats.misses,
                durationSeconds = durationSeconds,
                difficulty = Difficulty.fromGameSpeed(settings.gameSpeed).name,
                maxBugs = settings.maxBugs,
                bonusIntervalSec = settings.bonusIntervalSec,
                finishedAtEpochMillis = System.currentTimeMillis(),
            )
        )
    }
}
