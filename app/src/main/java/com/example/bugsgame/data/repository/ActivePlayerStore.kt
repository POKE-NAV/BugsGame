package com.example.bugsgame.data.repository

import com.example.bugsgame.model.Player
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Кто сейчас играет
 */
class ActivePlayerStore {
    private val _activePlayer = MutableStateFlow<Player?>(null)
    val activePlayer: StateFlow<Player?> = _activePlayer.asStateFlow()

    fun select(player: Player) {
        _activePlayer.value = player
    }

    fun clear() {
        _activePlayer.value = null
    }
}
