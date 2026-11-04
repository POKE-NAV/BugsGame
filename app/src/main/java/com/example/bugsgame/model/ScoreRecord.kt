package com.example.bugsgame.model

/**
 * Модель записи рекорда.
 */
data class ScoreRecord(
    val id: Long,
    val playerName: String,
    val score: Int,
    val hits: Int,
    val misses: Int,
    val difficulty: Difficulty,
    val durationSeconds: Int,
    val finishedAtEpochMillis: Long,
) {
    val totalTaps: Int
        get() = hits + misses

    val accuracyPercent: Double?
        get() = if (totalTaps == 0) null else hits * 100.0 / totalTaps
}
