package com.example.bugsgame.data.repository

import com.example.bugsgame.data.local.dao.PlayerDao
import com.example.bugsgame.data.mapper.toDomain
import com.example.bugsgame.data.mapper.toEntity
import com.example.bugsgame.model.Player
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlayerRepository(
    private val dao: PlayerDao,
) {
    fun observePlayers(): Flow<List<Player>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun getById(id: Long): Player? =
        dao.getById(id)?.toDomain()

    suspend fun findByFio(fio: String): Player? =
        dao.findByNormalizedName(normalizeFio(fio))?.toDomain()

    suspend fun save(player: Player): Player {
        val entity = player.toEntity(normalizeFio(player.fio))
        return if (player.id == 0L) {
            player.copy(id = dao.insert(entity))
        } else {
            dao.update(entity)
            player
        }
    }

    suspend fun delete(player: Player) {
        dao.delete(player.toEntity(normalizeFio(player.fio)))
    }

    companion object {
        fun normalizeFio(fio: String): String = fio.trim().lowercase()
    }
}
