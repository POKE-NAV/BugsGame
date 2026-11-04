package com.example.bugsgame.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BugsDatabaseMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        BugsDatabase::class.java,
    )

    @Test
    fun migrate1To2_keepsBestSessionPerDifficulty() {
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL(
                """
                INSERT INTO players
                    (id, fio, normalizedFio, gender, course, difficulty, birthDateEpochDay)
                VALUES
                    (1, 'Иван Иванов', 'иван иванов', 'Мужской', '1 курс', 'EASY', 0)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO game_sessions
                    (id, playerId, score, hits, misses, durationSeconds,
                     difficulty, maxBugs, bonusIntervalSec, finishedAtEpochMillis)
                VALUES
                    (1, 1, 10, 1, 1, 60, 'EASY', 5, 15, 100),
                    (2, 1, 30, 2, 2, 60, 'EASY', 5, 15, 200),
                    (3, 1, 20, 1, 1, 60, 'HARD', 5, 15, 150)
                """.trimIndent()
            )
            close()
        }

        val database = helper.runMigrationsAndValidate(
            TEST_DB,
            2,
            true,
            BugsDatabase.MIGRATION_1_2,
        )

        database.query(
            "SELECT score FROM game_sessions WHERE playerId = 1 AND difficulty = 'EASY'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(30, cursor.getInt(0))
            assertFalse(cursor.moveToNext())
        }

        database.query(
            "SELECT COUNT(*) FROM game_sessions WHERE playerId = 1"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(2, cursor.getInt(0))
        }

        database.query("PRAGMA table_info(players)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            var hasDifficultyColumn = false
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIndex) == "difficulty") {
                    hasDifficultyColumn = true
                }
            }
            assertFalse(hasDifficultyColumn)
        }

        database.close()
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
