package com.example.bugsgame.model.game

import com.example.bugsgame.model.GameSettings
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineGoldenBugTest {

    private fun settings(
        maxBugs: Int = 5,
        roundDurationSec: Int = 60,
    ) = GameSettings(
        gameSpeed = 2,
        maxBugs = maxBugs,
        bonusIntervalSec = 15,
        roundDurationSec = roundDurationSec,
    )

    private fun GameEngine.advance(
        seconds: Float,
        stepSec: Float = 1f / 60f,
    ) {
        var remaining = seconds
        while (remaining > 0.0001f) {
            val dt = minOf(stepSec, remaining)
            update(dt)
            remaining -= dt
        }
    }

    private fun GameEngine.goldenBug(): Bug? =
        state.bugs.firstOrNull { it.type == BugType.GOLDEN }

    @Test
    fun goldenBugSpawnsEveryTwentySeconds() {
        val engine = GameEngine(Random(1))
        engine.startRound(settings(), goldRatePerGram = 9753.47)

        engine.advance(19.5f)
        assertTrue(engine.state.bugs.none { it.type == BugType.GOLDEN })

        engine.advance(1.0f)
        val golden = engine.goldenBug()
        assertNotNull(golden)
        assertEquals(BugType.GOLDEN, golden?.type)
        assertEquals(98, golden?.rewardPoints) // round(9753.47 / 100)
    }

    @Test
    fun tappingGoldenBugAwardsPointsProportionalToGoldRate() {
        val engine = GameEngine(Random(2))
        engine.startRound(settings(), goldRatePerGram = 9753.47)
        engine.advance(20.2f)

        val golden = engine.goldenBug() ?: error("Золотой жук не появился")
        val result = engine.handleTap(golden.x, golden.y)

        assertTrue(result is TapResult.Hit)
        val hit = result as TapResult.Hit
        assertEquals(BugType.GOLDEN, hit.bug.type)
        assertEquals(98, hit.points)
        assertEquals(98, engine.state.stats.score)
        assertEquals(1, engine.state.stats.hits)
        assertTrue(engine.state.bugs.none { it.id == golden.id })
    }

    @Test
    fun updatedGoldRateChangesRewardOfNextGoldenBug() {
        val engine = GameEngine(Random(3))
        engine.startRound(settings(), goldRatePerGram = 5000.0)

        engine.advance(20.2f)
        val firstGolden = engine.goldenBug() ?: error("Первый золотой жук не появился")
        assertEquals(50, firstGolden.rewardPoints)
        engine.handleTap(firstGolden.x, firstGolden.y)

        engine.updateGoldRate(12000.0)

        engine.advance(20.2f)
        val secondGolden = engine.goldenBug() ?: error("Второй золотой жук не появился")
        assertEquals(120, secondGolden.rewardPoints)
    }

    @Test
    fun fallsBackToDefaultPointsWhenGoldRateIsUnknown() {
        val engine = GameEngine(Random(4))
        engine.startRound(settings(), goldRatePerGram = null)
        engine.advance(20.2f)

        val golden = engine.goldenBug()
        assertNotNull(golden)
        assertEquals(GameConfig.FALLBACK_GOLD_POINTS, golden?.rewardPoints)
    }

    @Test
    fun goldenBugSpawnsEvenWhenMaxBugsReached() {
        val engine = GameEngine(Random(5))
        engine.startRound(settings(maxBugs = 1), goldRatePerGram = 9753.47)
        engine.advance(20.2f)

        assertNotNull(engine.goldenBug())
        val regularCount = engine.state.bugs.count { it.type != BugType.GOLDEN }
        assertTrue(regularCount <= 1)
    }

    @Test
    fun goldenBugDisappearsAfterLifetime() {
        val engine = GameEngine(Random(6))
        engine.startRound(settings(), goldRatePerGram = 9753.47)
        engine.advance(20.2f)
        assertNotNull(engine.goldenBug())

        engine.advance(10.5f)
        assertTrue(engine.state.bugs.none { it.type == BugType.GOLDEN })
    }

    @Test
    fun restartResetsGoldenTimerAndUsesNewRate() {
        val engine = GameEngine(Random(7))
        engine.startRound(settings(), goldRatePerGram = 9753.47)
        engine.advance(20.2f)
        assertNotNull(engine.goldenBug())

        engine.startRound(settings(), goldRatePerGram = 5000.0)

        assertTrue(engine.state.bugs.none { it.type == BugType.GOLDEN })
        engine.advance(19.5f)
        assertTrue(engine.state.bugs.none { it.type == BugType.GOLDEN })

        engine.advance(1.0f)
        assertEquals(50, engine.goldenBug()?.rewardPoints)
    }

    @Test
    fun goldPointsFormulaIsLinearInRate() {
        assertEquals(98, GameConfig.goldPoints(9753.47))
        assertEquals(50, GameConfig.goldPoints(5000.0))
        assertEquals(GameConfig.FALLBACK_GOLD_POINTS, GameConfig.goldPoints(null))
        assertEquals(GameConfig.FALLBACK_GOLD_POINTS, GameConfig.goldPoints(0.0))
    }
}
