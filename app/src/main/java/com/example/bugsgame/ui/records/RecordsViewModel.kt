package com.example.bugsgame.ui.records

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bugsgame.data.repository.GameSessionRepository
import com.example.bugsgame.data.repository.PlayerRepository
import com.example.bugsgame.model.Difficulty
import com.example.bugsgame.model.Player
import com.example.bugsgame.model.ScoreRecord
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class RecordsFilter(
    val playerId: Long? = null,
    val difficulty: Difficulty? = null,
)

class RecordsViewModel(
    private val sessionRepository: GameSessionRepository,
    playerRepository: PlayerRepository,
) : ViewModel() {

    private val selectedPlayerId = MutableStateFlow<Long?>(null)
    private val selectedDifficulty = MutableStateFlow<Difficulty?>(null)

    val filter: StateFlow<RecordsFilter> =
        combine(selectedPlayerId, selectedDifficulty) { playerId, difficulty ->
            RecordsFilter(playerId, difficulty)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RecordsFilter(),
        )

    val players: StateFlow<List<Player>> =
        playerRepository.observePlayers().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val records: StateFlow<List<ScoreRecord>> =
        combine(selectedPlayerId, selectedDifficulty) { playerId, difficulty ->
            RecordsFilter(playerId, difficulty)
        }.flatMapLatest { filter ->
            sessionRepository.observeRecords(
                playerId = filter.playerId,
                difficulty = filter.difficulty,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun onPlayerFilterChanged(playerId: Long?) {
        selectedPlayerId.value = playerId
    }

    fun onDifficultyFilterChanged(difficulty: Difficulty?) {
        selectedDifficulty.value = difficulty
    }
}
