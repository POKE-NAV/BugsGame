package com.example.bugsgame.model.game
data class ActiveBonus(
    val type: BonusType,
    val remainingSec: Float,                    //Остаток действия эффекта
    val totalSec: Float,                        //Полная длительность эффекта
) {
    val progress: Float
        get() = if (totalSec <= 0f) {
            0f
        } else {
            (remainingSec / totalSec).coerceIn(0f, 1f)
        }
}
