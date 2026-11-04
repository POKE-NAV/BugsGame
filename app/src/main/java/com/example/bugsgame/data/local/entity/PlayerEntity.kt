package com.example.bugsgame.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Игрок. Хранит только устойчивые данные, которые имеют смысл между сессиями.
 */
@Entity(
    tableName = "players",
    indices = [Index(value = ["normalizedFio"], unique = true)],
)
data class PlayerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fio: String,
    val normalizedFio: String,
    val gender: String,
    val course: String,
    val birthDateEpochDay: Long?,
)
