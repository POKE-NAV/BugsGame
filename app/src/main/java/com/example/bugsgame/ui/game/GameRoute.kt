package com.example.bugsgame.ui.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.bugsgame.data.sensor.TiltMapper
import com.example.bugsgame.model.game.GamePhase
import kotlinx.coroutines.awaitCancellation
import org.koin.androidx.compose.koinViewModel

@Composable
fun GameRoute(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    viewModel: GameViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activePlayer by viewModel.activePlayer.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val configuration = LocalConfiguration.current

    // Передаём в ViewModel текущий поворот экрана для корректного маппинга наклона.
    LaunchedEffect(configuration) {
        viewModel.onDisplayRotationChanged(
            view.display?.rotation ?: TiltMapper.ROTATION_0
        )
    }

    // Слушаем датчик наклона только пока вкладка «Игра» активна и экран виден.
    LaunchedEffect(isActive, lifecycleOwner) {
        if (!isActive) return@LaunchedEffect

        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.startTiltTracking()
            try {
                awaitCancellation()
            } finally {
                viewModel.stopTiltTracking()
            }
        }
    }

    // Если приложение ушло в фон — ставим игру на паузу.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE ||
                event == Lifecycle.Event.ON_STOP
            ) {
                viewModel.pause()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Если пользователь ушёл с вкладки игры — тоже пауза.
    LaunchedEffect(isActive) {
        if (!isActive) {
            viewModel.pause()
        }
    }

    // Сам игровой цикл.
    LaunchedEffect(isActive, state.phase) {
        if (!isActive || state.phase != GamePhase.RUNNING) {
            return@LaunchedEffect
        }

        var previousFrameNanos = withFrameNanos { it }

        while (isActive) {
            withFrameNanos { nowNanos ->
                val dtSec = (nowNanos - previousFrameNanos) / 1_000_000_000f
                previousFrameNanos = nowNanos

                if (dtSec > 0f) {
                    viewModel.onFrame(dtSec)
                }
            }
        }
    }

    GameScreen(
        state = state,
        activePlayerName = activePlayer?.fio,
        onStart = viewModel::startGame,
        onPause = viewModel::pause,
        onResume = viewModel::resume,
        onRestart = viewModel::restart,
        onTap = viewModel::onTap,
        modifier = modifier,
    )
}
