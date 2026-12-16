package com.example.bugsgame.model.game

data class BonusItem(
    val id: Long,                               //Уникальный идентификатор бонуса внутри раунда
    val type: BonusType,                        //Тип бонуса
    val x: Float,                               //X-координата центра бонуса
    val y: Float,                               //Y-координата центра бонуса
    val radius: Float,                          //Радиус зоны нажатия
    val remainingLifetimeSec: Float,            //Сколько секунд бонус ещё пробудет на поле
)
