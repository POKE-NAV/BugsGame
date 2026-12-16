package com.example.bugsgame.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bugsgame.data.SettingsRepository
import com.example.bugsgame.data.repository.ActivePlayerStore
import com.example.bugsgame.data.repository.GameSessionRepository
import com.example.bugsgame.data.repository.GoldRateRepository
import com.example.bugsgame.model.GoldRate
import com.example.bugsgame.model.Player
import com.example.bugsgame.model.game.GameEngine
import com.example.bugsgame.model.game.GameEngineState
import com.example.bugsgame.model.game.GamePhase
import com.example.bugsgame.model.game.TapResult
import com.example.bugsgame.widget.GoldWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class GameViewModel(
    private val sessionRepository: GameSessionRepository,
    private val activePlayerStore: ActivePlayerStore,
    private val goldRateRepository: GoldRateRepository,
    private val goldWidgetUpdater: GoldWidgetUpdater,
    private val settingsRepository: SettingsRepository = SettingsRepository.shared,
) : ViewModel() {

    private val engine = GameEngine()

    private val _state = MutableStateFlow(engine.state)
    val state: StateFlow<GameEngineState> = _state.asStateFlow()

    val activePlayer: StateFlow<Player?> = activePlayerStore.activePlayer

    val goldRate: StateFlow<GoldRate?> = goldRateRepository.goldRate

    private var roundPlayer: Player? = null
    private var sessionSaved = false

    init {
        // Сразу подставляем кэшированный курс, если он есть, и обновляем из сети.
        engine.updateGoldRate(goldRateRepository.goldRate.value?.ratePerGram)
        refreshGoldRate()
    }

    fun startGame() {
        val player = activePlayerStore.activePlayer.value ?: return

        roundPlayer = player
        sessionSaved = false

        engine.startRound(
            settings = settingsRepository.load(),
            goldRatePerGram = goldRateRepository.goldRate.value?.ratePerGram,
        )
        publishState()
    }

    private fun refreshGoldRate() {
        viewModelScope.launch {
            goldRateRepository.refresh().onSuccess { rate ->
                engine.updateGoldRate(rate.ratePerGram)
                goldWidgetUpdater.updateAll(rate)
            }
        }
    }

    fun restart() {
        startGame()
    }

    fun onFrame(dtSec: Float) {
        val wasRunning = engine.state.phase == GamePhase.RUNNING

        engine.update(dtSec)

        val updatedState = engine.state
        if (wasRunning &&
            updatedState.phase == GamePhase.FINISHED &&
            !sessionSaved
        ) {
            sessionSaved = true
            saveFinishedRound(updatedState)
        }

        publishState()
    }

    fun onTap(x: Float, y: Float): TapResult {
        val result = engine.handleTap(x, y)
        publishState()
        return result
    }

    fun pause() {
        engine.pause()
        publishState()
    }

    fun resume() {
        engine.resume()
        publishState()
    }

    /**
     * Сохраняет результат ровно один раз — по переходу RUNNING → FINISHED.
     * Запись идёт в viewModelScope и не блокирует UI-поток.
     */
    private fun saveFinishedRound(state: GameEngineState) {
        val player = roundPlayer ?: return
        val settings = state.settings
        val durationSeconds = state.elapsedSec.roundToInt().coerceAtLeast(1)

        viewModelScope.launch {
            runCatching {
                sessionRepository.saveFinishedRound(
                    player = player,
                    stats = state.stats,
                    settings = settings,
                    durationSeconds = durationSeconds,
                )
            }
        }
    }

    private fun publishState() {
        _state.value = engine.state
    }
}
