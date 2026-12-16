package com.example.bugsgame.model.game

import kotlin.math.sqrt

data class TiltVector(
    val x: Float = 0f,
    val y: Float = 0f,
) {
    val magnitude: Float
        get() = sqrt(x * x + y * y)

    companion object {
        val ZERO = TiltVector()
    }
}
