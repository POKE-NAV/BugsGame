package com.example.bugsgame.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Один завершённый раунд.
 */
@Entity(
    tableName = "game_sessions",
    foreignKeys = [
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["playerId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("playerId"),
        Index(value = ["playerId", "difficulty"], unique = true),
        Index("finishedAtEpochMillis"),
        Index("score"),
    ],
)
data class GameSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val playerId: Long,
    val score: Int,
    val hits: Int,
    val misses: Int,
    val durationSeconds: Int,
    val difficulty: String,
    val maxBugs: Int,
    val bonusIntervalSec: Int,
    val finishedAtEpochMillis: Long,
)
