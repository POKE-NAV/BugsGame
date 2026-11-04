package com.example.bugsgame.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.bugsgame.data.local.dao.GameSessionDao
import com.example.bugsgame.data.local.dao.PlayerDao
import com.example.bugsgame.data.local.entity.GameSessionEntity
import com.example.bugsgame.data.local.entity.PlayerEntity

/**
 * Точка входа в локальную базу данных.
 *
 * version 1 — первая схема (игрок со сложностью, история всех раундов).
 * version 2 — сложность убрана из игрока и берётся из скорости игры;
 *             у игрока хранится только лучший результат на каждую сложность.
 */
@Database(
    entities = [PlayerEntity::class, GameSessionEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class BugsDatabase : RoomDatabase() {

    abstract fun playerDao(): PlayerDao

    abstract fun gameSessionDao(): GameSessionDao

    companion object {
        private const val DATABASE_NAME = "bugs_game.db"

        @Volatile
        private var instance: BugsDatabase? = null

        fun getInstance(context: Context): BugsDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BugsDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }

        /**
         * 1 → 2:
         * - из players удаляется неиспользуемая колонка difficulty;
         * - game_sessions получает уникальный индекс (playerId, difficulty);
         * - дубликаты сессий схлопываются до лучшего результата.
         *
         * Таблицы пересоздаются, потому что SQLite на minSdk 24
         * не умеет DROP COLUMN, а удалять родительскую таблицу при
         * включённых внешних ключах опасно.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Сохраняем сессии во временной таблице без внешних ключей.
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS game_sessions_backup AS
                    SELECT * FROM game_sessions
                    """.trimIndent()
                )

                // Сначала удаляем дочернюю таблицу, потом родительскую.
                db.execSQL("DROP TABLE game_sessions")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS players_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        fio TEXT NOT NULL,
                        normalizedFio TEXT NOT NULL,
                        gender TEXT NOT NULL,
                        course TEXT NOT NULL,
                        birthDateEpochDay INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO players_new
                        (id, fio, normalizedFio, gender, course, birthDateEpochDay)
                    SELECT id, fio, normalizedFio, gender, course, birthDateEpochDay
                    FROM players
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE players")
                db.execSQL("ALTER TABLE players_new RENAME TO players")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "index_players_normalizedFio ON players (normalizedFio)"
                )

                // Пересоздаём сессии с внешним ключом и уникальным индексом.
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS game_sessions_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        playerId INTEGER NOT NULL,
                        score INTEGER NOT NULL,
                        hits INTEGER NOT NULL,
                        misses INTEGER NOT NULL,
                        durationSeconds INTEGER NOT NULL,
                        difficulty TEXT NOT NULL,
                        maxBugs INTEGER NOT NULL,
                        bonusIntervalSec INTEGER NOT NULL,
                        finishedAtEpochMillis INTEGER NOT NULL,
                        FOREIGN KEY(playerId) REFERENCES players(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO game_sessions_new
                        (id, playerId, score, hits, misses, durationSeconds,
                         difficulty, maxBugs, bonusIntervalSec, finishedAtEpochMillis)
                    SELECT id, playerId, score, hits, misses, durationSeconds,
                           difficulty, maxBugs, bonusIntervalSec, finishedAtEpochMillis
                    FROM game_sessions_backup
                    """.trimIndent()
                )

                // Оставляем только лучший результат на пару (playerId, difficulty).
                db.execSQL(
                    """
                    DELETE FROM game_sessions_new
                    WHERE id NOT IN (
                        SELECT best.id
                        FROM game_sessions_new best
                        WHERE NOT EXISTS (
                            SELECT 1
                            FROM game_sessions_new other
                            WHERE other.playerId = best.playerId
                              AND other.difficulty = best.difficulty
                              AND (
                                  other.score > best.score
                                  OR (
                                      other.score = best.score
                                      AND other.finishedAtEpochMillis > best.finishedAtEpochMillis
                                  )
                                  OR (
                                      other.score = best.score
                                      AND other.finishedAtEpochMillis = best.finishedAtEpochMillis
                                      AND other.id > best.id
                                  )
                              )
                        )
                    )
                    """.trimIndent()
                )

                db.execSQL("DROP TABLE game_sessions_backup")
                db.execSQL("ALTER TABLE game_sessions_new RENAME TO game_sessions")

                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_game_sessions_playerId " +
                        "ON game_sessions (playerId)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "index_game_sessions_playerId_difficulty " +
                        "ON game_sessions (playerId, difficulty)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS " +
                        "index_game_sessions_finishedAtEpochMillis " +
                        "ON game_sessions (finishedAtEpochMillis)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_game_sessions_score " +
                        "ON game_sessions (score)"
                )
            }
        }
    }
}
