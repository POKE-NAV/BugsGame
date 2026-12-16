package com.example.bugsgame.ui.game

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.bugsgame.R
import com.example.bugsgame.model.game.ActiveBonus
import com.example.bugsgame.model.game.BugType
import com.example.bugsgame.model.game.GameConfig
import com.example.bugsgame.model.game.GameEngineState
import com.example.bugsgame.model.game.GameField
import com.example.bugsgame.model.game.GamePhase
import com.example.bugsgame.model.game.TapResult
import java.util.Locale
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sin

// Главный экран игры: собирает HUD, игровое поле и оверлеи состояний (старт, пауза, результат).
@Composable
fun GameScreen(
    state: GameEngineState,
    activePlayerName: String?,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onTap: (Float, Float) -> TapResult,
    modifier: Modifier = Modifier,
) {
    val normalSprite = rememberBugSprite(BugType.NORMAL.visualResId)
    val fastSprite = rememberBugSprite(BugType.FAST.visualResId)
    val rareSprite = rememberBugSprite(BugType.RARE.visualResId)
    val coinImage = ImageBitmap.imageResource(R.drawable.coin)

    val coinPulse by rememberInfiniteTransition(label = "bonusCoin").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "coinPulse",
    )

    val sprites = remember(normalSprite, fastSprite, rareSprite) {
        mapOf(
            BugType.NORMAL to normalSprite,
            BugType.FAST to fastSprite,
            BugType.RARE to rareSprite,
        )
    }

    var lastTapText by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF2F2F2)),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            GameHud(
                state = state,
                onPause = onPause,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )

            GameFieldCanvas(
                state = state,
                sprites = sprites,
                coinImage = coinImage,
                coinPulse = coinPulse,
                onTap = onTap,
                onTapResult = { result ->
                    lastTapText = when (result) {
                        is TapResult.Hit -> "+${result.points}"
                        is TapResult.BonusTaken -> "Бонус: гравитация!"
                        TapResult.Miss -> "Промах"
                        TapResult.Ignored -> ""
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
            )
        }

        val activeBonus = state.activeBonus
        if (activeBonus != null) {
            ActiveBonusBanner(
                activeBonus = activeBonus,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 80.dp)
                    .pointerInput(Unit) {
                        // Баннер не должен пропускать тапы в поле.
                        detectTapGestures { }
                    },
            )
        }

        if (lastTapText.isNotEmpty()) {
            Text(
                text = lastTapText,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
                    .background(
                        color = Color.Black.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }

        when (state.phase) {
            GamePhase.READY -> StartOverlay(
                state = state,
                activePlayerName = activePlayerName,
                onStart = onStart,
            )

            GamePhase.PAUSED -> PauseOverlay(
                onResume = onResume,
                onRestart = onRestart,
            )

            GamePhase.FINISHED -> ResultOverlay(
                state = state,
                onRestart = onRestart,
            )

            GamePhase.RUNNING -> Unit
        }
    }
}

// Верхняя панель с очками, оставшимся временем и кнопкой паузы.
@Composable
private fun GameHud(
    state: GameEngineState,
    onPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(
                color = Color.White,
                shape = RoundedCornerShape(14.dp),
            )
            .border(
                width = 1.dp,
                color = Color.Black.copy(alpha = 0.2f),
                shape = RoundedCornerShape(14.dp),
            )
            .pointerInput(Unit) {
                // HUD не должен пропускать тапы в поле.
                detectTapGestures { }
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Очки: ${state.stats.score}",
            fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.weight(1f))

        Text(text = formatTime(state.remainingSec))

        if (state.phase == GamePhase.RUNNING) {
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(onClick = onPause) {
                Text("Пауза")
            }
        }
    }
}

// Игровое поле: масштабирует логические координаты под экран, обрабатывает тапы и рисует жуков.
@Composable
private fun GameFieldCanvas(
    state: GameEngineState,
    sprites: Map<BugType, BugSprite>,
    coinImage: ImageBitmap,
    coinPulse: Float,
    onTap: (Float, Float) -> TapResult,
    onTapResult: (TapResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val scale = minOf(
            widthPx / GameField.WIDTH,
            heightPx / GameField.HEIGHT,
        )
        val fieldWidthPx = GameField.WIDTH * scale      //Реальная ширина поля после масштабирования
        val fieldHeightPx = GameField.HEIGHT * scale    //Реальная высота поля после масштабирования
        val offsetX = (widthPx - fieldWidthPx) / 2f     //Координаты игрового поля
        val offsetY = (heightPx - fieldHeightPx) / 2f

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(scale, offsetX, offsetY) {
                    detectTapGestures { tapOffset ->
                        if (scale <= 0f) return@detectTapGestures

                        val logicalX = (tapOffset.x - offsetX) / scale
                        val logicalY = (tapOffset.y - offsetY) / scale

                        if (GameField.isInside(logicalX, logicalY)) {
                            onTapResult(onTap(logicalX, logicalY))
                        }
                    }
                },
        ) {
            drawRect(
                color = Color(0xFFF2F2F2),
                size = size,
            )

            drawRect(
                color = Color.White,
                topLeft = Offset(offsetX, offsetY),
                size = Size(fieldWidthPx, fieldHeightPx),
            )

            drawRect(
                color = Color.Black,
                topLeft = Offset(offsetX, offsetY),
                size = Size(fieldWidthPx, fieldHeightPx),
                style = Stroke(width = 3.dp.toPx()),
            )

            clipRect(
                left = offsetX,
                top = offsetY,
                right = offsetX + fieldWidthPx,
                bottom = offsetY + fieldHeightPx,
            ) {
                state.bugs.forEach { bug ->
                    val sprite = sprites[bug.type] ?: return@forEach

                    val centerX = offsetX + bug.x * scale
                    val centerY = offsetY + bug.y * scale
                    val drawSize = bug.size * scale

                    if (drawSize <= 0f) return@forEach

                    val destinationSize = IntSize(
                        width = drawSize.roundToInt().coerceAtLeast(1),
                        height = drawSize.roundToInt().coerceAtLeast(1),
                    )

                    val angleDegrees =
                        bug.directionRad * (180f / PI.toFloat()) + 90f

                    withTransform({
                        translate(
                            left = centerX - drawSize / 2f,
                            top = centerY - drawSize / 2f,
                        )
                        rotate(
                            degrees = angleDegrees,
                            pivot = Offset(drawSize / 2f, drawSize / 2f),
                        )
                    }) {
                        drawImage(
                            image = sprite.image,
                            srcOffset = sprite.srcOffset,
                            srcSize = sprite.srcSize,
                            dstOffset = IntOffset.Zero,
                            dstSize = destinationSize,
                            filterQuality = FilterQuality.High,
                        )
                    }
                }

                // Монетка «Гравитация» поверх жуков
                state.bonus?.let { bonus ->
                    val centerX = offsetX + bonus.x * scale
                    val centerY = offsetY + bonus.y * scale
                    val pulsePhase = coinPulse * TWO_PI
                    val pulse = 1f + 0.07f * sin(pulsePhase)
                    val drawSize = bonus.radius * 2f * scale * pulse

                    if (drawSize > 0f) {
                        val destinationSize = IntSize(
                            width = drawSize.roundToInt().coerceAtLeast(1),
                            height = drawSize.roundToInt().coerceAtLeast(1),
                        )

                        withTransform({
                            translate(
                                left = centerX - drawSize / 2f,
                                top = centerY - drawSize / 2f,
                            )
                            rotate(
                                degrees = 6f * sin(pulsePhase),
                                pivot = Offset(drawSize / 2f, drawSize / 2f),
                            )
                        }) {
                            drawImage(
                                image = coinImage,
                                srcOffset = IntOffset.Zero,
                                srcSize = IntSize(coinImage.width, coinImage.height),
                                dstOffset = IntOffset.Zero,
                                dstSize = destinationSize,
                                filterQuality = FilterQuality.High,
                            )
                        }

                        val ttlProgress = (bonus.remainingLifetimeSec / GameConfig.BONUS_TTL_SEC)
                            .coerceIn(0f, 1f)
                        val ringRadius = bonus.radius * scale * 1.14f

                        drawArc(
                            color = Color(0xFFFFA000),
                            startAngle = -90f,
                            sweepAngle = 360f * ttlProgress,
                            useCenter = false,
                            topLeft = Offset(centerX - ringRadius, centerY - ringRadius),
                            size = Size(ringRadius * 2f, ringRadius * 2f),
                            style = Stroke(width = 3.dp.toPx()),
                        )
                    }
                }
            }
        }
    }
}

private data class BugSprite(
    val image: ImageBitmap,         // Растровое изображение
    val srcOffset: IntOffset,       // Координаты пикселя x y (координаты левого верхнего)
    val srcSize: IntSize,           // Размер (ширины и высоты) в целочисленных пикселях вырезаемой области
)

// Загружает спрайт жука из ресурса и кэширует его обрезанную версию.
@Composable
private fun rememberBugSprite(resId: Int): BugSprite {
    val image = ImageBitmap.imageResource(resId)
    return remember(image) {
        image.toCroppedBugSprite()
    }
}

// Обрезает спрайт по границам непрозрачных пикселей, чтобы убрать пустые поля вокруг жука.
private fun ImageBitmap.toCroppedBugSprite(): BugSprite {
    val pixels = toPixelMap()

    var left = width
    var top = height
    var right = -1
    var bottom = -1

    for (y in 0 until height) {
        for (x in 0 until width) {
            if (pixels[x, y].alpha > 0.05f) {
                if (x < left) left = x
                if (x > right) right = x
                if (y < top) top = y
                if (y > bottom) bottom = y
            }
        }
    }

    if (right < left || bottom < top) {
        return BugSprite(
            image = this,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(width, height),
        )
    }

    val padding = 2
    val safeLeft = (left - padding).coerceAtLeast(0)
    val safeTop = (top - padding).coerceAtLeast(0)
    val safeRight = (right + padding).coerceAtMost(width - 1)
    val safeBottom = (bottom + padding).coerceAtMost(height - 1)

    return BugSprite(
        image = this,
        srcOffset = IntOffset(safeLeft, safeTop),
        srcSize = IntSize(
            width = safeRight - safeLeft + 1,
            height = safeBottom - safeTop + 1,
        ),
    )
}

// Баннер активного эффекта бонуса с обратным отсчётом.
@Composable
private fun ActiveBonusBanner(
    activeBonus: ActiveBonus,
    modifier: Modifier = Modifier,
) {
    Text(
        text = String.format(
            Locale.US,
            "Гравитация: %.1f с",
            activeBonus.remainingSec.coerceAtLeast(0f),
        ),
        modifier = modifier
            .background(
                color = Color(0xFFFFC107),
                shape = RoundedCornerShape(12.dp),
            )
            .border(
                width = 1.dp,
                color = Color(0xFFB8860B),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        color = Color.Black,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelLarge,
    )
}

// Оверлей стартового экрана с правилами и кнопкой начала игры.
@Composable
private fun StartOverlay(
    state: GameEngineState,
    activePlayerName: String?,
    onStart: () -> Unit,
) {
    OverlayScrim {
        Text(
            text = "Жуки",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Нажимайте на жуков и набирайте очки.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = "Обычный +1 · быстрый +3 · редкий +5",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = "Раунд ${state.settings.roundDurationSec} с · " +
                "до ${state.settings.maxBugs} жуков",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = "Раз в ${state.settings.bonusGravityIntervalSec} с появляется монетка: " +
                "собери её — жуки на ${GameConfig.BONUS_EFFECT_DURATION_SEC.toInt()} с " +
                "попадут под гравитацию наклона телефона.",
            style = MaterialTheme.typography.bodyMedium,
        )

        if (!state.tiltAvailable) {
            Text(
                text = "Датчик наклона не найден — бонус «Гравитация» отключён.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        if (activePlayerName == null) {
            Text(
                text = "Сначала зарегистрируйтесь или выберите игрока " +
                    "во вкладке «Игрок».",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        } else {
            Text(
                text = "Игрок: $activePlayerName",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        Button(
            onClick = onStart,
            enabled = activePlayerName != null,
        ) {
            Text("Начать игру")
        }
    }
}

// Оверлей паузы с кнопками продолжения и перезапуска.
@Composable
private fun PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
) {
    OverlayScrim {
        Text(
            text = "Пауза",
            style = MaterialTheme.typography.headlineMedium,
        )
        Button(onClick = onResume) {
            Text("Продолжить")
        }
        OutlinedButton(onClick = onRestart) {
            Text("Начать заново")
        }
    }
}

// Оверлей с итогами раунда: очки, попадания, промахи и точность.
@Composable
private fun ResultOverlay(
    state: GameEngineState,
    onRestart: () -> Unit,
) {
    OverlayScrim {
        Text(
            text = "Раунд завершён",
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = "Очки: ${state.stats.score}",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(text = "Попадания: ${state.stats.hits}")
        Text(text = "Промахи: ${state.stats.misses}")
        Text(text = "Точность: ${formatAccuracy(state.stats.accuracyPercent)}")
        Button(onClick = onRestart) {
            Text("Играть снова")
        }
    }
}

// Общая подложка-затемнение с карточкой для всех оверлеев.
@Composable
private fun OverlayScrim(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center,
    ) {
        Card(modifier = Modifier.padding(24.dp)) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                content()
            }
        }
    }
}

// Форматирует оставшееся время в строку вида "мм:сс".
private fun formatTime(remainingSec: Float): String {
    val totalSeconds = ceil(remainingSec).toInt().coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

// Форматирует точность в строку с одним знаком после запятой и знаком процента.
private fun formatAccuracy(value: Double): String =
    String.format(Locale.US, "%.1f%%", value)

private val TWO_PI: Float = (2.0 * PI).toFloat()
