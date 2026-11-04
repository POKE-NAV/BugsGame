package com.example.bugsgame.data.local.entity

/**
 * Плоская строка результата JOIN-запроса: сессия + имя игрока.
 * Room заполняет этот класс по именам колонок из SELECT.
 */
data class RecordRow(
    val id: Long,
    val playerName: String,
    val score: Int,
    val hits: Int,
    val misses: Int,
    val difficulty: String,
    val durationSeconds: Int,
    val finishedAtEpochMillis: Long,
)
