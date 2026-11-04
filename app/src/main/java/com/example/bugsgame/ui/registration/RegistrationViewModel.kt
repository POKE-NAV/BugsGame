package com.example.bugsgame.ui.registration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bugsgame.data.repository.ActivePlayerStore
import com.example.bugsgame.data.repository.PlayerRepository
import com.example.bugsgame.model.Player
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

object RegistrationOptions {
    val genders = listOf("Мужской", "Женский")
    val courses = listOf("1 курс", "2 курс", "3 курс", "4 курс")
}

data class RegistrationUiState(
    val fio: String = "",
    val gender: String = RegistrationOptions.genders.first(),
    val course: String = RegistrationOptions.courses.first(),
    val birthDate: LocalDate? = null,

    val savedPlayers: List<Player> = emptyList(),
    val activePlayer: Player? = null,
    val isSaving: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

class RegistrationViewModel(
    private val playerRepository: PlayerRepository,
    private val activePlayerStore: ActivePlayerStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegistrationUiState())
    val uiState: StateFlow<RegistrationUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            playerRepository.observePlayers().collect { players ->
                _uiState.update { it.copy(savedPlayers = players) }
            }
        }

        viewModelScope.launch {
            activePlayerStore.activePlayer.collect { player ->
                _uiState.update { it.copy(activePlayer = player) }
            }
        }
    }

    fun onFioChanged(value: String) = update { it.copy(fio = value) }

    fun onGenderChanged(value: String) = update { it.copy(gender = value) }

    fun onCourseChanged(value: String) = update { it.copy(course = value) }

    fun onBirthDateChanged(value: LocalDate?) = update { it.copy(birthDate = value) }

    fun savePlayer() {
        val state = _uiState.value
        val fio = state.fio.trim()

        if (fio.isBlank()) {
            update { it.copy(error = "Введите ФИО", message = null) }
            return
        }
        if (state.birthDate == null) {
            update { it.copy(error = "Выберите дату рождения", message = null) }
            return
        }

        _uiState.update { it.copy(isSaving = true, error = null, message = null) }

        viewModelScope.launch {
            runCatching {
                val existing = playerRepository.findByFio(fio)
                val player = (existing ?: Player()).copy(
                    fio = fio,
                    gender = state.gender,
                    course = state.course,
                    birthDate = state.birthDate,
                )

                val saved = playerRepository.save(player)
                activePlayerStore.select(saved)

                (existing != null) to saved
            }.onSuccess { (updated, saved) ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        message = if (updated) {
                            "Данные игрока «${saved.fio}» обновлены"
                        } else {
                            "Игрок «${saved.fio}» сохранён"
                        },
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = "Не удалось сохранить игрока: ${error.message}",
                    )
                }
            }
        }
    }

    fun selectPlayer(player: Player) {
        activePlayerStore.select(player)
        _uiState.update {
            it.copy(
                error = null,
                message = "Выбран игрок «${player.fio}»",
            )
        }
    }

    fun deletePlayer(player: Player) {
        viewModelScope.launch {
            runCatching {
                playerRepository.delete(player)
                if (activePlayerStore.activePlayer.value?.id == player.id) {
                    activePlayerStore.clear()
                }
            }.onSuccess {
                _uiState.update {
                    it.copy(error = null, message = "Игрок «${player.fio}» удалён")
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(error = "Не удалось удалить игрока: ${error.message}")
                }
            }
        }
    }

    fun clearMessages() = update { it.copy(error = null, message = null) }

    private fun update(transform: (RegistrationUiState) -> RegistrationUiState) {
        _uiState.update(transform)
    }
}
