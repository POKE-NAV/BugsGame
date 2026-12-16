package com.example.bugsgame.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bugsgame.audio.SoundPlayer
import com.example.bugsgame.data.SettingsRepository
import com.example.bugsgame.data.repository.ActivePlayerStore
import com.example.bugsgame.data.repository.GameSessionRepository
import com.example.bugsgame.data.sensor.TiltMapper
import com.example.bugsgame.data.sensor.TiltSensorSource
import com.example.bugsgame.model.Player
import com.example.bugsgame.model.game.GameEngine
import com.example.bugsgame.model.game.GameEngineState
import com.example.bugsgame.model.game.GamePhase
import com.example.bugsgame.model.game.TapResult
import com.example.bugsgame.model.game.TiltVector
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class GameViewModel(
    private val sessionRepository: GameSessionRepository,
    private val activePlayerStore: ActivePlayerStore,
    private val tiltSensorSource: TiltSensorSource,
    private val soundPlayer: SoundPlayer,
    private val settingsRepository: SettingsRepository = SettingsRepository.shared,
) : ViewModel() {

    private val engine = GameEngine()

    private val _state = MutableStateFlow(engine.state)
    val state: StateFlow<GameEngineState> = _state.asStateFlow()

    val activePlayer: StateFlow<Player?> = activePlayerStore.activePlayer

    private var roundPlayer: Player? = null
    private var sessionSaved = false

    private var tiltJob: Job? = null
    private var displayRotation: Int = TiltMapper.ROTATION_0
    private var currentTilt: TiltVector = TiltVector.ZERO
    private var screamActive: Boolean = false

    fun startGame() {
        val player = activePlayerStore.activePlayer.value ?: return

        roundPlayer = player
        sessionSaved = false

        engine.startRound(
            settings = settingsRepository.load(),
            tiltAvailable = tiltSensorSource.isAvailable,
        )
        publishState()
    }

    fun restart() {
        startGame()
    }

    fun onFrame(dtSec: Float) {
        val wasRunning = engine.state.phase == GamePhase.RUNNING

        engine.update(dtSec, currentTilt)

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

    fun onDisplayRotationChanged(rotation: Int) {
        displayRotation = rotation
    }

    // Запуск прослушивания датчика наклона (только пока экран активен)
    fun startTiltTracking() {
        if (tiltJob?.isActive == true) return

        if (!tiltSensorSource.isAvailable) {
            currentTilt = TiltVector.ZERO
            return
        }

        tiltJob = viewModelScope.launch {
            tiltSensorSource.observe { displayRotation }
                .catch { currentTilt = TiltVector.ZERO }
                .collect { tilt -> currentTilt = tilt }
        }
    }

    fun stopTiltTracking() {
        tiltJob?.cancel()
        tiltJob = null
        currentTilt = TiltVector.ZERO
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

    // Синхронизирует звук крика жуков с активным эффектом бонуса
    private fun syncSound() {
        val state = engine.state
        val effectActive = state.phase == GamePhase.RUNNING && state.activeBonus != null

        if (effectActive) {
            // startScream сам игнорирует повторный вызов, пока поток уже играет,
            // и даёт шанс запуститься, если сэмпл догрузился позже.
            soundPlayer.startScream()
            screamActive = true
            soundPlayer.updateScream(currentTilt.magnitude)
        } else if (screamActive) {
            soundPlayer.stopScream()
            screamActive = false
        }
    }

    private fun publishState() {
        _state.value = engine.state
        syncSound()
    }

    override fun onCleared() {
        stopTiltTracking()
        soundPlayer.stopScream()
        screamActive = false
        super.onCleared()
    }
}
