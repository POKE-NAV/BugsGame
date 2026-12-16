package com.example.bugsgame.model.game

import com.example.bugsgame.R

enum class BugType(
    val points: Int,            //Очки за жука
    val baseSpeed: Float,       //Базовая скорость
    val size: Float,            //Размер жука
    val spawnWeight: Int,       //Вес при случайном выборе во время спавна
    val lifetimeSec: Float?,    //Время жизни
    val visualResId: Int        //Ресурс для отрисовки
) {
    NORMAL(
        points = 1,
        baseSpeed = 220f,
        size = 170f,
        spawnWeight = 70,
        lifetimeSec = null,
        visualResId = R.mipmap.normal_foreground
    ),
    FAST(
        points = 3,
        baseSpeed = 400f,
        size = 130f,
        spawnWeight = 25,
        lifetimeSec = null,
        visualResId = R.mipmap.fast_foreground
    ),
    RARE(
        points = 5,
        baseSpeed = 280f,
        size = 110f,
        spawnWeight = 5,
        lifetimeSec = 6f,
        visualResId = R.mipmap.rare_foreground
    ),
    GOLDEN(
        points = 0,
        baseSpeed = 260f,
        size = 150f,
        spawnWeight = 0,
        lifetimeSec = 10f,
        visualResId = R.drawable.golden_bug
    )
}