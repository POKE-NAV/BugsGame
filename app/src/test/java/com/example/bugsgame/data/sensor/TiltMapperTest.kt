package com.example.bugsgame.data.sensor

import com.example.bugsgame.model.game.GameConfig
import com.example.bugsgame.model.game.TiltVector
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.sqrt

class TiltMapperTest {

    private val g = GameConfig.GRAVITY_EARTH

    @Test
    fun portraitUprightFallsDown() {
        val result = TiltMapper.map(
            gravityX = 0f,
            gravityY = g,
            rotation = TiltMapper.ROTATION_0,
            smoothingAlpha = 1f,
            deadzone = 0f,
        )

        assertEquals(0f, result.x, 0.001f)
        assertEquals(1f, result.y, 0.001f)
    }

    @Test
    fun rotation90MapsGravityToScreenDown() {
        val result = TiltMapper.map(
            gravityX = g,
            gravityY = 0f,
            rotation = TiltMapper.ROTATION_90,
            smoothingAlpha = 1f,
            deadzone = 0f,
        )

        assertEquals(0f, result.x, 0.001f)
        assertEquals(1f, result.y, 0.001f)
    }

    @Test
    fun rotation180MapsGravityToScreenDown() {
        val result = TiltMapper.map(
            gravityX = 0f,
            gravityY = -g,
            rotation = TiltMapper.ROTATION_180,
            smoothingAlpha = 1f,
            deadzone = 0f,
        )

        assertEquals(0f, result.x, 0.001f)
        assertEquals(1f, result.y, 0.001f)
    }

    @Test
    fun rotation270MapsGravityToScreenDown() {
        val result = TiltMapper.map(
            gravityX = -g,
            gravityY = 0f,
            rotation = TiltMapper.ROTATION_270,
            smoothingAlpha = 1f,
            deadzone = 0f,
        )

        assertEquals(0f, result.x, 0.001f)
        assertEquals(1f, result.y, 0.001f)
    }

    @Test
    fun deadzoneZeroesSmallTilt() {
        val result = TiltMapper.map(
            gravityX = 0f,
            gravityY = 0.5f,
            rotation = TiltMapper.ROTATION_0,
            smoothingAlpha = 1f,
        )

        assertEquals(TiltVector.ZERO, result)
    }

    @Test
    fun magnitudeIsClampedToOne() {
        val result = TiltMapper.map(
            gravityX = 20f,
            gravityY = -20f,
            rotation = TiltMapper.ROTATION_0,
            smoothingAlpha = 1f,
            deadzone = 0f,
        )

        val magnitude = sqrt(result.x * result.x + result.y * result.y)
        assertEquals(1f, magnitude, 0.001f)
        assertEquals(-1f / sqrt(2f), result.x, 0.001f)
        assertEquals(-1f / sqrt(2f), result.y, 0.001f)
    }

    @Test
    fun smoothingMovesGradually() {
        val previous = TiltVector(1f, 0f)
        val result = TiltMapper.map(
            gravityX = 0f,
            gravityY = g,
            rotation = TiltMapper.ROTATION_0,
            previous = previous,
            smoothingAlpha = 0.5f,
            deadzone = 0f,
        )

        assertEquals(0.5f, result.x, 0.001f)
        assertEquals(0.5f, result.y, 0.001f)
    }
}
