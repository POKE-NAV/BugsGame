package com.example.bugsgame.ui.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bugsgame.model.game.GamePhase
import org.koin.androidx.compose.koinViewModel

@Composable
fun GameRoute(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    viewModel: GameViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activePlayer by viewModel.activePlayer.collectAsStateWithLifecycle()
    val goldRate by viewModel.goldRate.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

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
        goldRate = goldRate,
        onStart = viewModel::startGame,
        onPause = viewModel::pause,
        onResume = viewModel::resume,
        onRestart = viewModel::restart,
        onTap = viewModel::onTap,
        modifier = modifier,
    )
}
