package com.example.bugsgame.data.local

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.bugsgame.data.local.entity.GameSessionEntity
import com.example.bugsgame.data.local.entity.PlayerEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BugsDatabaseTest {

    private lateinit var database: BugsDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, BugsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertPlayer_andObserve() = runBlocking {
        val id = database.playerDao().insert(player("Иван Иванов"))

        val players = database.playerDao().observeAll().first()

        assertEquals(1, players.size)
        assertEquals(id, players.first().id)
        assertEquals("Иван Иванов", players.first().fio)
    }

    @Test
    fun duplicateNormalizedFio_isRejected() {
        runBlocking {
            database.playerDao().insert(player("Иван Иванов"))
        }

        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking {
                database.playerDao().insert(player("  иван иванов  "))
            }
        }
    }

    @Test
    fun bestSession_isInsertedAndUpdatedOnlyForHigherScore() = runBlocking {
        val playerId = database.playerDao().insert(player("Пётр Петров"))
        val dao = database.gameSessionDao()

        dao.saveBestSession(session(playerId, score = 10, finishedAt = 100))

        var rows = dao.observeBest().first()
        assertEquals(1, rows.size)
        assertEquals(10, rows.first().score)

        dao.saveBestSession(session(playerId, score = 20, finishedAt = 200))

        rows = dao.observeBest().first()
        assertEquals(1, rows.size)
        assertEquals(20, rows.first().score)

        // Более слабая попытка не должна перезаписывать рекорд.
        dao.saveBestSession(session(playerId, score = 5, finishedAt = 300))

        rows = dao.observeBest().first()
        assertEquals(1, rows.size)
        assertEquals(20, rows.first().score)
    }

    @Test
    fun records_areSortedByScoreDescending() = runBlocking {
        val firstPlayer = database.playerDao().insert(player("Первый Игрок"))
        val secondPlayer = database.playerDao().insert(player("Второй Игрок"))
        val dao = database.gameSessionDao()

        dao.saveBestSession(session(firstPlayer, score = 10, finishedAt = 100))
        dao.saveBestSession(session(secondPlayer, score = 30, finishedAt = 200))

        val rows = dao.observeBest().first()

        assertEquals(listOf(30, 10), rows.map { it.score })
        assertEquals("Второй Игрок", rows.first().playerName)
    }

    @Test
    fun samePlayerCanHaveRecordOnEachDifficulty() = runBlocking {
        val playerId = database.playerDao().insert(player("Иван Иванов"))
        val dao = database.gameSessionDao()

        dao.saveBestSession(session(playerId, score = 10, finishedAt = 100, difficulty = "EASY"))
        dao.saveBestSession(session(playerId, score = 20, finishedAt = 200, difficulty = "HARD"))

        val rows = dao.observeBest().first()

        assertEquals(2, rows.size)
        assertEquals(listOf(20, 10), rows.map { it.score })
    }

    @Test
    fun sessionWithUnknownPlayer_isRejected() {
        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking {
                database.gameSessionDao().insert(
                    session(playerId = 9999, score = 10, finishedAt = 100)
                )
            }
        }
    }

    @Test
    fun deletingPlayer_cascadesSessions() = runBlocking {
        val entity = player("Сидор Сидоров")
        val playerId = database.playerDao().insert(entity)
        database.gameSessionDao().saveBestSession(
            session(playerId = playerId, score = 10, finishedAt = 100)
        )

        val stored = database.playerDao().getById(playerId)!!
        database.playerDao().delete(stored)

        assertTrue(database.gameSessionDao().observeBest().first().isEmpty())
    }

    private fun player(fio: String) = PlayerEntity(
        fio = fio,
        normalizedFio = fio.trim().lowercase(),
        gender = "Мужской",
        course = "1 курс",
        birthDateEpochDay = 0L,
    )

    private fun session(
        playerId: Long,
        score: Int,
        finishedAt: Long,
        difficulty: String = "EASY",
    ) = GameSessionEntity(
        playerId = playerId,
        score = score,
        hits = 1,
        misses = 1,
        durationSeconds = 60,
        difficulty = difficulty,
        maxBugs = 5,
        bonusIntervalSec = 15,
        finishedAtEpochMillis = finishedAt,
    )
}
