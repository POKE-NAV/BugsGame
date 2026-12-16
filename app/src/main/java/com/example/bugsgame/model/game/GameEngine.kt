package com.example.bugsgame.model.game

import com.example.bugsgame.model.GameSettings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GameEngine(
    private val random: Random = Random.Default
) {
    var state: GameEngineState = GameEngineState()              //Состояния
        private set

    private var nextBugId: Long = 1L                            //Уникальные id жуков
    private var nextBonusId: Long = 1L                          //Уникальные id бонусов
    private var elapsedSec: Float = 0f                          //Сколько секунд прошло с начала раунда
    private var spawnCooldownSec: Float = 0f                    //Таймер обычного спавна
    private var rareCooldownSec: Float = 0f                     //Таймер появления редкого жука
    private var bonusGravityCooldownSec: Float = 0f             //Таймер появления монетки «Гравитация»
    private var currentSettings: GameSettings = GameSettings()  //Настройки текущего раунда
    private var bugs: MutableList<Bug> = mutableListOf()        //Список жуков
    private var bonus: BonusItem? = null                        //Монетка на поле
    private var activeBonus: ActiveBonus? = null                //Активный эффект бонуса
    private var tiltAvailable: Boolean = true                    //Есть ли датчик наклона

    //Начало нового раунда
    fun startRound(
        settings: GameSettings,
        tiltAvailable: Boolean = true,
    ) {
        currentSettings = settings.copy(
            gameSpeed = settings.gameSpeed.coerceAtLeast(1),
            maxBugs = settings.maxBugs.coerceAtLeast(1),
            bonusIntervalSec = settings.bonusIntervalSec.coerceAtLeast(1),
            bonusGravityIntervalSec = settings.bonusGravityIntervalSec.coerceAtLeast(1),
            roundDurationSec = settings.roundDurationSec.coerceAtLeast(1),
        )
        this.tiltAvailable = tiltAvailable

        nextBugId = 1L
        nextBonusId = 1L
        elapsedSec = 0f
        spawnCooldownSec = GameConfig.SPAWN_INTERVAL_SEC
        rareCooldownSec = currentSettings.bonusIntervalSec.toFloat()
        bonusGravityCooldownSec = currentSettings.bonusGravityIntervalSec.toFloat()
        bugs = mutableListOf()
        bonus = null
        activeBonus = null

        val initialBugs = minOf(
            GameConfig.INITIAL_BUGS,
            currentSettings.maxBugs,
        )

        repeat(initialBugs) {
            bugs += createBug(initial = true)
        }

        publishState(
            phase = GamePhase.RUNNING,
            stats = RoundStats(),
        )
    }

    //Обновление кадров игры
    fun update(
        dtSec: Float,
        tilt: TiltVector = TiltVector.ZERO,
    ) {
        if (state.phase != GamePhase.RUNNING) return
        if (dtSec <= 0f) return

        val safeDt = dtSec.coerceIn(0f, GameConfig.MAX_FRAME_DT_SEC)
        if (safeDt <= 0f) return

        elapsedSec += safeDt

        val durationSec = currentSettings.roundDurationSec.toFloat()

        if (elapsedSec >= durationSec) {
            elapsedSec = durationSec
            finishActiveBonus()
            bonus = null
            publishState(phase = GamePhase.FINISHED)
            return
        }

        bugs = if (activeBonus != null) {
            updateBugsWithGravity(safeDt, tilt).toMutableList()
        } else {
            bugs
                .map { updateBugMovement(it, safeDt) }
                .toMutableList()
        }

        bugs = bugs
            .mapNotNull { updateBugLifetime(it, safeDt) }
            .toMutableList()

        updateActiveBonus(safeDt)
        updateBonusLifetime(safeDt)
        updateSpawning(safeDt)

        publishState(phase = GamePhase.RUNNING)
    }

    //Обработка нажатия по игровому полю
    fun handleTap(x: Float, y: Float): TapResult {
        if (state.phase != GamePhase.RUNNING) return TapResult.Ignored
        if (!GameField.isInside(x, y)) return TapResult.Ignored

        val hitBonus = findHitBonus(x, y)
        if (hitBonus != null) {
            bonus = null
            activeBonus = ActiveBonus(
                type = hitBonus.type,
                remainingSec = GameConfig.BONUS_EFFECT_DURATION_SEC,
                totalSec = GameConfig.BONUS_EFFECT_DURATION_SEC,
            )

            publishState(phase = GamePhase.RUNNING)

            return TapResult.BonusTaken(bonus = hitBonus)
        }

        val hitBug = findHitBug(x, y)

        if (hitBug != null) {
            bugs.remove(hitBug)

            val updatedStats = state.stats.copy(
                score = state.stats.score + hitBug.type.points,
                hits = state.stats.hits + 1,
            )

            publishState(
                phase = GamePhase.RUNNING,
                stats = updatedStats,
            )

            return TapResult.Hit(
                bug = hitBug,
                points = hitBug.type.points,
            )
        }

        val updatedStats = state.stats.copy(
            score = maxOf(
                GameConfig.MIN_SCORE,
                state.stats.score - GameConfig.MISS_PENALTY,
            ),
            misses = state.stats.misses + 1,
        )

        publishState(
            phase = GamePhase.RUNNING,
            stats = updatedStats,
        )

        return TapResult.Miss
    }

    fun pause() {
        if (state.phase == GamePhase.RUNNING) {
            publishState(phase = GamePhase.PAUSED)
        }
    }

    fun resume() {
        if (state.phase == GamePhase.PAUSED) {
            publishState(phase = GamePhase.RUNNING)
        }
    }

    //Движение жука в обычном режиме
    private fun updateBugMovement(bug: Bug, dtSec: Float): Bug {
        val velocityX = cos(bug.directionRad) * bug.speed
        val velocityY = sin(bug.directionRad) * bug.speed

        var newX = bug.x + velocityX * dtSec
        var newY = bug.y + velocityY * dtSec

        var newVelocityX = velocityX
        var newVelocityY = velocityY
        var bounced = false

        val minX = bug.radius
        val maxX = GameField.WIDTH - bug.radius
        val minY = bug.radius
        val maxY = GameField.HEIGHT - bug.radius

        if (newX < minX && velocityX < 0f) {
            newX = minX
            newVelocityX = -velocityX
            bounced = true
        } else if (newX > maxX && velocityX > 0f) {
            newX = maxX
            newVelocityX = -velocityX
            bounced = true
        }

        if (newY < minY && velocityY < 0f) {
            newY = minY
            newVelocityY = -velocityY
            bounced = true
        } else if (newY > maxY && velocityY > 0f) {
            newY = maxY
            newVelocityY = -velocityY
            bounced = true
        }

        newX = GameField.clampX(newX, bug.radius)
        newY = GameField.clampY(newY, bug.radius)

        val newDirection = if (bounced) {
            atan2(newVelocityY, newVelocityX)
        } else {
            bug.directionRad
        }

        return Bug(
            id = bug.id,
            type = bug.type,
            x = newX,
            y = newY,
            directionRad = newDirection,
            speed = bug.speed,
            size = bug.size,
            remainingLifetimeSec = bug.remainingLifetimeSec,
        )
    }

    //Движение жуков под действием гравитации по наклону телефона.
    //Жуки не ползут сами, а скатываются в сторону наклона, сталкиваясь друг с другом и со стенами.
    private fun updateBugsWithGravity(
        dtSec: Float,
        tilt: TiltVector,
    ): List<Bug> {
        if (bugs.isEmpty()) return bugs

        val bodies = bugs.map { bug ->
            GravityBody(
                bug = bug,
                x = bug.x,
                y = bug.y,
                vx = bug.vx,
                vy = bug.vy,
            )
        }

        val gravityX = tilt.x * GameConfig.GRAVITY_ACCEL
        val gravityY = tilt.y * GameConfig.GRAVITY_ACCEL

        val steps = ceil(dtSec / GameConfig.PHYSICS_SUBSTEP_SEC)
            .toInt()
            .coerceIn(1, GameConfig.MAX_PHYSICS_SUBSTEPS)
        val stepSec = dtSec / steps
        val dampingFactor = exp(-GameConfig.BONUS_DAMPING * stepSec)
        val maxSpeedSq = GameConfig.BONUS_MAX_SPEED * GameConfig.BONUS_MAX_SPEED

        repeat(steps) {
            bodies.forEach { body ->
                body.vx = (body.vx + gravityX * stepSec) * dampingFactor
                body.vy = (body.vy + gravityY * stepSec) * dampingFactor

                val speedSq = body.vx * body.vx + body.vy * body.vy
                if (speedSq > maxSpeedSq) {
                    val factor = GameConfig.BONUS_MAX_SPEED / sqrt(speedSq)
                    body.vx *= factor
                    body.vy *= factor
                }

                body.x += body.vx * stepSec
                body.y += body.vy * stepSec
            }

            bodies.forEach { resolveWallCollision(it) }

            repeat(GameConfig.COLLISION_ITERATIONS) {
                resolvePairCollisions(bodies)
            }

            bodies.forEach { clampToField(it) }
        }

        return bodies.map { body ->
            val speed = hypot(body.vx, body.vy)
            val direction = if (speed > GameConfig.SPEED_EPSILON) {
                atan2(body.vy, body.vx)
            } else {
                body.bug.directionRad
            }

            Bug(
                id = body.bug.id,
                type = body.bug.type,
                x = body.x,
                y = body.y,
                directionRad = direction,
                speed = speed,
                size = body.bug.size,
                remainingLifetimeSec = body.bug.remainingLifetimeSec,
            )
        }
    }

    //Столкновение жука со стеной игрового поля
    private fun resolveWallCollision(body: GravityBody) {
        val radius = body.bug.radius
        val minX = radius
        val maxX = GameField.WIDTH - radius
        val minY = radius
        val maxY = GameField.HEIGHT - radius

        if (body.x < minX) {
            body.x = minX
            if (body.vx < 0f) {
                body.vx = bounceVelocity(body.vx)
                body.vy *= GameConfig.WALL_FRICTION
            }
        } else if (body.x > maxX) {
            body.x = maxX
            if (body.vx > 0f) {
                body.vx = bounceVelocity(body.vx)
                body.vy *= GameConfig.WALL_FRICTION
            }
        }

        if (body.y < minY) {
            body.y = minY
            if (body.vy < 0f) {
                body.vy = bounceVelocity(body.vy)
                body.vx *= GameConfig.WALL_FRICTION
            }
        } else if (body.y > maxY) {
            body.y = maxY
            if (body.vy > 0f) {
                body.vy = bounceVelocity(body.vy)
                body.vx *= GameConfig.WALL_FRICTION
            }
        }
    }

    //Отражение нормальной составляющей скорости у стены.
    //Медленные удары гасятся полностью, чтобы жуки не дрожали, прижатые к стене.
    private fun bounceVelocity(velocity: Float): Float {
        val speed = abs(velocity)
        return if (speed > GameConfig.WALL_MIN_BOUNCE_SPEED) {
            -velocity * GameConfig.WALL_RESTITUTION
        } else {
            0f
        }
    }

    //Расталкивание жуков, чтобы они не слипались в одну точку
    private fun resolvePairCollisions(bodies: List<GravityBody>) {
        for (i in bodies.indices) {
            val first = bodies[i]
            for (j in i + 1 until bodies.size) {
                val second = bodies[j]

                val dx = second.x - first.x
                val dy = second.y - first.y
                val radiusSum = first.bug.radius + second.bug.radius
                val distanceSq = dx * dx + dy * dy

                if (distanceSq >= radiusSum * radiusSum) continue

                if (distanceSq <= MIN_DISTANCE_SQ) {
                    // Центры совпали — разводим по вертикали, чтобы не делить на ноль.
                    first.y -= 0.5f
                    second.y += 0.5f
                    continue
                }

                val distance = sqrt(distanceSq)
                val normalX = dx / distance
                val normalY = dy / distance
                val overlap = radiusSum - distance

                val firstInvMass = 1f / (first.bug.radius * first.bug.radius)
                val secondInvMass = 1f / (second.bug.radius * second.bug.radius)
                val invMassSum = firstInvMass + secondInvMass

                // Позиционная коррекция: более лёгкий (мелкий) жук сдвигается сильнее.
                val correction = overlap * GameConfig.COLLISION_CORRECTION
                first.x -= normalX * correction * (firstInvMass / invMassSum)
                first.y -= normalY * correction * (firstInvMass / invMassSum)
                second.x += normalX * correction * (secondInvMass / invMassSum)
                second.y += normalY * correction * (secondInvMass / invMassSum)

                val relativeVelocityX = second.vx - first.vx
                val relativeVelocityY = second.vy - first.vy
                val velocityAlongNormal =
                    relativeVelocityX * normalX + relativeVelocityY * normalY

                if (velocityAlongNormal < 0f) {
                    val restitution = if (-velocityAlongNormal > GameConfig.COLLISION_MIN_BOUNCE_SPEED) {
                        GameConfig.COLLISION_RESTITUTION
                    } else {
                        0f
                    }
                    val impulse = -(1f + restitution) * velocityAlongNormal / invMassSum
                    first.vx -= impulse * firstInvMass * normalX
                    first.vy -= impulse * firstInvMass * normalY
                    second.vx += impulse * secondInvMass * normalX
                    second.vy += impulse * secondInvMass * normalY
                }
            }
        }
    }

    private fun clampToField(body: GravityBody) {
        body.x = GameField.clampX(body.x, body.bug.radius)
        body.y = GameField.clampY(body.y, body.bug.radius)
    }

    //Обновление таймера активного бонуса и возврат жуков к обычному движению
    private fun updateActiveBonus(dtSec: Float) {
        val current = activeBonus ?: return
        val remaining = current.remainingSec - dtSec

        if (remaining <= 0f) {
            finishActiveBonus()
        } else {
            activeBonus = current.copy(remainingSec = remaining)
        }
    }

    private fun finishActiveBonus() {
        if (activeBonus == null) return

        activeBonus = null

        val normalSpeedMultiplier = GameConfig.speedMultiplier(currentSettings.gameSpeed)

        bugs = bugs.map { bug ->
            Bug(
                id = bug.id,
                type = bug.type,
                x = bug.x,
                y = bug.y,
                directionRad = bug.directionRad,
                speed = bug.type.baseSpeed * normalSpeedMultiplier,
                size = bug.size,
                remainingLifetimeSec = bug.remainingLifetimeSec,
            )
        }.toMutableList()
    }

    //Уменьшает время жизни монетки на поле
    private fun updateBonusLifetime(dtSec: Float) {
        val current = bonus ?: return
        val remaining = current.remainingLifetimeSec - dtSec

        bonus = if (remaining <= 0f) {
            null
        } else {
            current.copy(remainingLifetimeSec = remaining)
        }
    }

    //Уменьшает время жизни жука
    private fun updateBugLifetime(bug: Bug, dtSec: Float): Bug? {
        val remaining = bug.remainingLifetimeSec ?: return bug
        val updatedRemaining = remaining - dtSec

        if (updatedRemaining <= 0f) {
            return null
        }

        return Bug(
            id = bug.id,
            type = bug.type,
            x = bug.x,
            y = bug.y,
            directionRad = bug.directionRad,
            speed = bug.speed,
            size = bug.size,
            remainingLifetimeSec = updatedRemaining,
        )
    }

    //Обновление таймеров спавна жуков и бонусов
    private fun updateSpawning(dtSec: Float) {
        spawnCooldownSec -= dtSec

        if (spawnCooldownSec <= 0f &&
            bugs.size < currentSettings.maxBugs
        ) {
            bugs += createBug(initial = false)
            spawnCooldownSec = GameConfig.SPAWN_INTERVAL_SEC
        }

        rareCooldownSec -= dtSec

        if (rareCooldownSec <= 0f) {
            rareCooldownSec = currentSettings.bonusIntervalSec.toFloat()

            val rareCount = bugs.count { it.type == BugType.RARE }
            val hasFreeSlot = bugs.size < currentSettings.maxBugs

            if (rareCount < GameConfig.MAX_RARE_ON_FIELD && hasFreeSlot) {
                bugs += createBug(
                    initial = false,
                    forcedType = BugType.RARE,
                )
            }
        }

        // Монетка «Гравитация»: только если датчик наклона доступен.
        if (!tiltAvailable) return

        bonusGravityCooldownSec -= dtSec

        if (bonusGravityCooldownSec <= 0f &&
            bonus == null &&
            activeBonus == null
        ) {
            bonus = createBonus()
            bonusGravityCooldownSec = currentSettings.bonusGravityIntervalSec.toFloat()
        }
    }

    //Поиск бонуса под точкой нажатия
    private fun findHitBonus(x: Float, y: Float): BonusItem? {
        val current = bonus ?: return null

        val dx = current.x - x
        val dy = current.y - y
        val hitRadius = current.radius + GameConfig.TAP_TOLERANCE_LOGICAL

        return if (dx * dx + dy * dy <= hitRadius * hitRadius) current else null
    }

    //Поиск ближайшего к точке тапа жука, который попадает в зону поражения.
    private fun findHitBug(x: Float, y: Float): Bug? {
        var bestBug: Bug? = null
        var bestDistanceSquared = Float.MAX_VALUE

        bugs.forEach { bug ->
            val dx = bug.x - x
            val dy = bug.y - y
            val distanceSquared = dx * dx + dy * dy

            val hitRadius = bug.radius + GameConfig.TAP_TOLERANCE_LOGICAL
            val hitRadiusSquared = hitRadius * hitRadius

            if (distanceSquared <= hitRadiusSquared &&
                distanceSquared < bestDistanceSquared
            ) {
                bestBug = bug
                bestDistanceSquared = distanceSquared
            }
        }

        return bestBug
    }

    //Создание монетки в случайной точке поля подальше от жуков
    private fun createBonus(): BonusItem {
        val radius = GameConfig.BONUS_RADIUS
        val margin = radius + GameConfig.SPAWN_MARGIN
        val minX = margin
        val maxX = GameField.WIDTH - margin
        val minY = margin
        val maxY = GameField.HEIGHT - margin

        val minDistance = radius * GameConfig.BONUS_SPAWN_MIN_DISTANCE_FACTOR
        val minDistanceSq = minDistance * minDistance

        var bestX = (minX + maxX) / 2f
        var bestY = (minY + maxY) / 2f
        var bestDistanceSq = -1f

        var attempt = 0
        while (attempt < GameConfig.BONUS_SPAWN_ATTEMPTS) {
            val candidateX = randomBetween(minX, maxX)
            val candidateY = randomBetween(minY, maxY)
            val distanceSq = nearestBugDistanceSquared(candidateX, candidateY)

            if (distanceSq >= minDistanceSq) {
                bestX = candidateX
                bestY = candidateY
                break
            }

            if (distanceSq > bestDistanceSq) {
                bestDistanceSq = distanceSq
                bestX = candidateX
                bestY = candidateY
            }

            attempt++
        }

        return BonusItem(
            id = nextBonusId++,
            type = BonusType.GRAVITY,
            x = bestX,
            y = bestY,
            radius = radius,
            remainingLifetimeSec = GameConfig.BONUS_TTL_SEC,
        )
    }

    private fun nearestBugDistanceSquared(x: Float, y: Float): Float {
        var best = Float.MAX_VALUE
        bugs.forEach { bug ->
            val dx = bug.x - x
            val dy = bug.y - y
            val distanceSq = dx * dx + dy * dy
            if (distanceSq < best) best = distanceSq
        }
        return best
    }

    //Создание нового жука
    private fun createBug(
        initial: Boolean,
        forcedType: BugType? = null,
    ): Bug {
        val type = forcedType ?: pickBugType()
        val radius = type.size / 2f

        val spawnPoint = if (initial) {
            createInitialSpawnPoint(radius)
        } else {
            createEdgeSpawnPoint(radius)
        }

        return Bug(
            id = nextBugId++,
            type = type,
            x = spawnPoint.x,
            y = spawnPoint.y,
            directionRad = spawnPoint.directionRad,
            speed = type.baseSpeed * GameConfig.speedMultiplier(
                currentSettings.gameSpeed,
            ),
            size = type.size,
            remainingLifetimeSec = type.lifetimeSec,
        )
    }

    //Выбор типа жука
    private fun pickBugType(): BugType {
        val rareCount = bugs.count { it.type == BugType.RARE }

        val allowedTypes = BugType.entries.filter { type ->
            type != BugType.RARE ||
                rareCount < GameConfig.MAX_RARE_ON_FIELD
        }

        val totalWeight = allowedTypes.sumOf { it.spawnWeight }
        if (totalWeight <= 0) return BugType.NORMAL

        var roll = random.nextInt(totalWeight)

        allowedTypes.forEach { type ->
            if (roll < type.spawnWeight) {
                return type
            }
            roll -= type.spawnWeight
        }

        return BugType.NORMAL
    }

    //Стартовая позиция внутри поля.
    private fun createInitialSpawnPoint(radius: Float): SpawnPoint {
        val margin = radius + GameConfig.SPAWN_MARGIN

        return SpawnPoint(
            x = randomBetween(
                from = margin,
                to = GameField.WIDTH - margin,
            ),
            y = randomBetween(
                from = margin,
                to = GameField.HEIGHT - margin,
            ),
            directionRad = random.nextFloat() * TWO_PI,
        )
    }

    //Стартовая позиция у края экрана
    private fun createEdgeSpawnPoint(radius: Float): SpawnPoint {
        val margin = radius + GameConfig.SPAWN_MARGIN
        val minX = margin
        val maxX = GameField.WIDTH - margin
        val minY = margin
        val maxY = GameField.HEIGHT - margin

        return when (random.nextInt(4)) {
            // Левая сторона, движение вправо.
            0 -> SpawnPoint(
                x = minX,
                y = randomBetween(minY, maxY),
                directionRad = 0f + randomSpread(),
            )

            // Правая сторона, движение влево.
            1 -> SpawnPoint(
                x = maxX,
                y = randomBetween(minY, maxY),
                directionRad = PI.toFloat() + randomSpread(),
            )

            // Верхняя сторона, движение вниз.
            2 -> SpawnPoint(
                x = randomBetween(minX, maxX),
                y = minY,
                directionRad = HALF_PI + randomSpread(),
            )

            // Нижняя сторона, движение вверх.
            else -> SpawnPoint(
                x = randomBetween(minX, maxX),
                y = maxY,
                directionRad = -HALF_PI + randomSpread(),
            )
        }
    }

    private fun randomBetween(from: Float, to: Float): Float =
        from + random.nextFloat() * (to - from)

    private fun randomSpread(): Float =
        (random.nextFloat() - 0.5f) * HALF_PI

    private fun publishState(
        phase: GamePhase,
        stats: RoundStats = state.stats,
    ) {
        val durationSec = currentSettings.roundDurationSec.toFloat()
        val remainingSec = (durationSec - elapsedSec).coerceAtLeast(0f)

        state = GameEngineState(
            phase = phase,
            bugs = bugs.toList(),
            stats = stats,
            remainingSec = remainingSec,
            elapsedSec = elapsedSec,
            settings = currentSettings,
            bonus = bonus,
            activeBonus = activeBonus,
            tiltAvailable = tiltAvailable,
        )
    }

    private data class SpawnPoint(
        val x: Float,
        val y: Float,
        val directionRad: Float,
    )

    private class GravityBody(
        val bug: Bug,
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
    )

    private companion object {
        private val TWO_PI: Float = (2.0 * PI).toFloat()
        private val HALF_PI: Float = (PI / 2.0).toFloat()
        private const val MIN_DISTANCE_SQ: Float = 0.0001f
    }
}
