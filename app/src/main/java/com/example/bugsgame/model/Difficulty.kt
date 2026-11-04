package com.example.bugsgame.model

/**
 * Уровень сложности игры.
 */
enum class Difficulty(val title: String) {
    EASY("Легкий"),
    MEDIUM("Средний"),
    HARD("Сложный");

    companion object {
        fun fromCode(code: String?): Difficulty =
            entries.firstOrNull { it.name == code } ?: EASY

        fun fromGameSpeed(gameSpeed: Int): Difficulty = when (gameSpeed.coerceIn(1, 3)) {
            1 -> EASY
            2 -> MEDIUM
            else -> HARD
        }
    }
}
