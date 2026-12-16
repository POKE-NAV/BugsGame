package com.example.bugsgame.model.game

import com.example.bugsgame.model.GameSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class GameEngineBonusTest {

    private fun settings(
        bonusGravityIntervalSec: Int = 15,
        bonusIntervalSec: Int = 15,
        maxBugs: Int = 5,
        roundDurationSec: Int = 60,
    ) = GameSettings(
        gameSpeed = 2,
        maxBugs = maxBugs,
        bonusIntervalSec = bonusIntervalSec,
        roundDurationSec = roundDurationSec,
        bonusGravityIntervalSec = bonusGravityIntervalSec,
    )

    private fun GameEngine.advance(
        seconds: Float,
        tilt: TiltVector = TiltVector.ZERO,
        stepSec: Float = 1f / 60f,
    ) {
        var remaining = seconds
        while (remaining > 0.0001f) {
            val dt = minOf(stepSec, remaining)
            update(dt, tilt)
            remaining -= dt
        }
    }

    private fun GameEngine.collectBonus(tilt: TiltVector = TiltVector.ZERO) {
        val bonus = state.bonus ?: error("Бонус ещё не появился")
        val result = handleTap(bonus.x, bonus.y)
        assertTrue(result is TapResult.BonusTaken)
    }

    @Test
    fun bonusSpawnsAfterConfiguredInterval() {
        val engine = GameEngine(Random(1))
        engine.startRound(settings(bonusGravityIntervalSec = 15), tiltAvailable = true)

        engine.advance(14.5f)
        assertNull(engine.state.bonus)

        engine.advance(1.0f)
        val bonus = engine.state.bonus
        assertNotNull(bonus)
        assertEquals(BonusType.GRAVITY, bonus?.type)
    }

    @Test
    fun bonusDoesNotSpawnWhenTiltUnavailable() {
        val engine = GameEngine(Random(2))
        engine.startRound(
            settings(bonusGravityIntervalSec = 5),
            tiltAvailable = false,
        )

        engine.advance(20f)
        assertNull(engine.state.bonus)
    }

    @Test
    fun onlyOneBonusOnFieldAndNoSpawnWhileEffectActive() {
        val engine = GameEngine(Random(3))
        engine.startRound(settings(bonusGravityIntervalSec = 5), tiltAvailable = true)

        engine.advance(5.2f)
        val firstBonus = engine.state.bonus
        assertNotNull(firstBonus)

        // Пока монетка лежит на поле, вторая не появляется.
        engine.advance(4.0f)
        assertEquals(firstBonus?.id, engine.state.bonus?.id)

        engine.collectBonus()
        assertNull(engine.state.bonus)
        assertNotNull(engine.state.activeBonus)

        // Эффект ещё активен (7 с), таймер следующей монетки уже истёк — спавн заблокирован.
        engine.advance(5.0f)
        assertNotNull(engine.state.activeBonus)
        assertNull(engine.state.bonus)
    }

    @Test
    fun tappingBonusActivatesEffectWithoutChangingStats() {
        val engine = GameEngine(Random(4))
        engine.startRound(settings(bonusGravityIntervalSec = 15), tiltAvailable = true)
        engine.advance(15.2f)

        val bonus = engine.state.bonus ?: error("Бонус не появился")
        val result = engine.handleTap(bonus.x, bonus.y)

        assertTrue(result is TapResult.BonusTaken)
        assertNull(engine.state.bonus)

        val active = engine.state.activeBonus
        assertNotNull(active)
        assertEquals(GameConfig.BONUS_EFFECT_DURATION_SEC, active!!.remainingSec, 0.001f)
        assertEquals(GameConfig.BONUS_EFFECT_DURATION_SEC, active.totalSec, 0.001f)

        assertEquals(0, engine.state.stats.score)
        assertEquals(0, engine.state.stats.hits)
        assertEquals(0, engine.state.stats.misses)
    }

    @Test
    fun gravityMovesBugsTowardsTiltDirection() {
        val engine = GameEngine(Random(5))
        engine.startRound(settings(), tiltAvailable = true)
        engine.advance(15.2f)
        engine.collectBonus()

        val before = engine.state.bugs.associate { it.id to it.y }
        engine.advance(1.5f, tilt = TiltVector(0f, 1f))

        val tracked = engine.state.bugs.filter { it.id in before }
        assertTrue(tracked.isNotEmpty())

        // Ни один жук не поднялся вверх, а большинство скатилось заметно вниз.
        tracked.forEach { bug ->
            assertTrue(bug.y >= (before[bug.id] ?: 0f) - 0.01f)
        }
        val movedDown = tracked.count { bug ->
            bug.y > (before[bug.id] ?: 0f) + 100f ||
                bug.y >= GameField.HEIGHT - bug.radius - 1f
        }
        assertTrue(movedDown > 0)
    }

    @Test
    fun gravityChangesDirectionWithTilt() {
        val downEngine = GameEngine(Random(6))
        downEngine.startRound(settings(), tiltAvailable = true)
        downEngine.advance(15.2f)
        downEngine.collectBonus()
        downEngine.advance(1.5f, tilt = TiltVector(0f, 1f))

        val upEngine = GameEngine(Random(6))
        upEngine.startRound(settings(), tiltAvailable = true)
        upEngine.advance(15.2f)
        upEngine.collectBonus()
        upEngine.advance(1.5f, tilt = TiltVector(0f, -1f))

        val downAverageY = downEngine.state.bugs.map { it.y }.average()
        val upAverageY = upEngine.state.bugs.map { it.y }.average()
        assertTrue(downAverageY > upAverageY + 100.0)
    }

    @Test
    fun bugsDoNotOverlapAndDoNotCollapseIntoOnePoint() {
        val engine = GameEngine(Random(7))
        engine.startRound(settings(maxBugs = 8), tiltAvailable = true)
        engine.advance(15.2f)
        engine.collectBonus()
        engine.advance(2.5f, tilt = TiltVector(0.707f, 0.707f))

        val bugs = engine.state.bugs
        assertTrue(bugs.size >= 2)

        for (i in bugs.indices) {
            for (j in i + 1 until bugs.size) {
                val minDistance = bugs[i].radius + bugs[j].radius
                val distance = hypot(
                    bugs[i].x - bugs[j].x,
                    bugs[i].y - bugs[j].y,
                )
                assertTrue(
                    "Жуки перекрываются: $distance < $minDistance",
                    distance >= minDistance - 6f,
                )
            }
        }

        val distinctPositions = bugs.map { it.x to it.y }.distinct().size
        assertTrue(distinctPositions >= 2)
    }

    @Test
    fun effectExpiresAfterSevenSecondsAndRestoresNormalSpeed() {
        val engine = GameEngine(Random(8))
        val roundSettings = settings()
        engine.startRound(roundSettings, tiltAvailable = true)
        engine.advance(15.2f)
        engine.collectBonus()

        engine.advance(6.8f, tilt = TiltVector(0f, 1f))
        assertNotNull(engine.state.activeBonus)

        engine.advance(0.5f, tilt = TiltVector(0f, 1f))
        assertNull(engine.state.activeBonus)

        val speedMultiplier = GameConfig.speedMultiplier(roundSettings.gameSpeed)
        engine.state.bugs.forEach { bug ->
            assertEquals(
                bug.type.baseSpeed * speedMultiplier,
                bug.speed,
                0.01f,
            )
        }
    }

    @Test
    fun uncollectedBonusDisappearsAfterTtl() {
        val engine = GameEngine(Random(9))
        engine.startRound(settings(bonusGravityIntervalSec = 15), tiltAvailable = true)

        engine.advance(15.2f)
        assertNotNull(engine.state.bonus)

        engine.advance(GameConfig.BONUS_TTL_SEC + 0.5f)
        assertNull(engine.state.bonus)
    }

    @Test
    fun restartClearsBonusAndEffect() {
        val engine = GameEngine(Random(10))
        engine.startRound(settings(), tiltAvailable = true)
        engine.advance(15.2f)
        engine.collectBonus()
        assertNotNull(engine.state.activeBonus)

        engine.startRound(settings(), tiltAvailable = true)

        assertNull(engine.state.bonus)
        assertNull(engine.state.activeBonus)
        assertEquals(0f, engine.state.elapsedSec, 0.001f)
    }

    @Test
    fun rareBugTimerIsIndependentFromGravityBonusTimer() {
        val engine = GameEngine(Random(11))
        engine.startRound(
            settings(
                bonusGravityIntervalSec = 5,
                bonusIntervalSec = 15,
                maxBugs = 100,
            ),
            tiltAvailable = true,
        )

        engine.advance(5.2f)
        assertNotNull(engine.state.bonus)
        assertTrue(engine.state.bugs.none { it.type == BugType.RARE })

        engine.advance(10.0f)
        assertTrue(engine.state.bugs.any { it.type == BugType.RARE })
    }
}
