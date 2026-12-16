package com.example.bugsgame.data.sensor

import com.example.bugsgame.model.game.GameConfig
import com.example.bugsgame.model.game.TiltVector
import kotlin.math.sqrt

object TiltMapper {

    const val ROTATION_0: Int = 0
    const val ROTATION_90: Int = 1
    const val ROTATION_180: Int = 2
    const val ROTATION_270: Int = 3

    fun map(
        gravityX: Float,
        gravityY: Float,
        rotation: Int,
        previous: TiltVector = TiltVector.ZERO,
        smoothingAlpha: Float = GameConfig.TILT_SMOOTHING_ALPHA,
        deadzone: Float = GameConfig.TILT_DEADZONE,
    ): TiltVector {
        val screenX: Float
        val screenYDown: Float
        when (rotation) {
            ROTATION_90 -> {
                screenX = gravityY
                screenYDown = gravityX
            }

            ROTATION_180 -> {
                screenX = gravityX
                screenYDown = -gravityY
            }

            ROTATION_270 -> {
                screenX = -gravityY
                screenYDown = -gravityX
            }

            else -> {
                screenX = -gravityX
                screenYDown = gravityY
            }
        }

        val magnitudeG = sqrt(screenX * screenX + screenYDown * screenYDown)
        val rawMagnitude = magnitudeG / GameConfig.GRAVITY_EARTH

        val target = if (magnitudeG <= 0.0001f || rawMagnitude <= deadzone) {
            TiltVector.ZERO
        } else {
            val magnitude = ((rawMagnitude - deadzone) / (1f - deadzone)).coerceIn(0f, 1f)
            val directionX = screenX / magnitudeG
            val directionY = screenYDown / magnitudeG
            TiltVector(
                x = directionX * magnitude,
                y = directionY * magnitude,
            )
        }

        val alpha = smoothingAlpha.coerceIn(0f, 1f)
        return TiltVector(
            x = previous.x + (target.x - previous.x) * alpha,
            y = previous.y + (target.y - previous.y) * alpha,
        )
    }
}
