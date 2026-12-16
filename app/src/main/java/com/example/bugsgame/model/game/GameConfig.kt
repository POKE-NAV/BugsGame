package com.example.bugsgame.model.game

object GameConfig {
    const val INITIAL_BUGS: Int = 3                 //Сколько жуков создать в начале раунда
    const val SPAWN_INTERVAL_SEC: Float = 0.8f      //Интервал обычного спавна
    const val MAX_FRAME_DT_SEC: Float = 0.1f        //Максимальный dt одного кадра
    const val TAP_TOLERANCE_LOGICAL: Float = 20f    //Дополнительный допуск при проверке попадания, в логических единицах
    const val MISS_PENALTY: Int = 1                 //Штраф за промах
    const val MIN_SCORE: Int = 0                    //Минимальное значение счёта
    const val MAX_RARE_ON_FIELD: Int = 1            //Максимум редких жуков на поле одновременно
    const val SPAWN_MARGIN: Float = 24f             //Отступ при спавне жука за краем поля

    // Бонус Гравитация (монетка).
    const val BONUS_EFFECT_DURATION_SEC: Float = 7f         //Фиксированная длительность эффекта
    const val BONUS_TTL_SEC: Float = 8f                     //Сколько монетка лежит на поле
    const val BONUS_RADIUS: Float = 70f                     //Радиус монетки в логических единицах
    const val BONUS_SPAWN_MIN_DISTANCE_FACTOR: Float = 3f   //Минимальное удаление от жуков при спавне (в радиусах монетки)
    const val BONUS_SPAWN_ATTEMPTS: Int = 12                //Попыток подобрать «свободное» место для монетки

    // Физика гравитационного эффекта: жуки ведут себя как камешки в наклонённой бутылке.
    const val GRAVITY_ACCEL: Float = 2600f                  //Ускорение при полном наклоне
    const val BONUS_MAX_SPEED: Float = 1600f                //Ограничение скорости во время эффекта
    const val BONUS_DAMPING: Float = 1.5f                   //Вязкое трение
    const val PHYSICS_SUBSTEP_SEC: Float = 1f / 120f        //Фиксированный подшаг интегрирования
    const val MAX_PHYSICS_SUBSTEPS: Int = 12                //Максимум подшагов за кадр
    const val COLLISION_ITERATIONS: Int = 3                 //Итераций разрешения столкновений за подшаг
    const val COLLISION_RESTITUTION: Float = 0.25f          //Упругость столкновения жуков
    const val COLLISION_MIN_BOUNCE_SPEED: Float = 70f       //Минимальная скорость сближения для отскока
    const val COLLISION_CORRECTION: Float = 0.8f            //Доля исправления перекрытия за итерацию
    const val WALL_RESTITUTION: Float = 0.25f               //Упругость удара о стену
    const val WALL_FRICTION: Float = 0.85f                  //Касательное трение о стену
    const val WALL_MIN_BOUNCE_SPEED: Float = 80f            //Минимальная скорость удара о стену для отскока
    const val SPEED_EPSILON: Float = 1f                     //Скорость, ниже которой направление не пересчитывается

    // Датчик наклона.
    const val GRAVITY_EARTH: Float = 9.81f                  //Нормировочное значение гравитации, м/с²
    const val TILT_DEADZONE: Float = 0.08f                  //Мёртвая зона наклона (доля от g)
    const val TILT_SMOOTHING_ALPHA: Float = 0.2f            //Сглаживание показаний датчика

    fun speedMultiplier(gameSpeed: Int): Float =    //Перевод пользовательских настроек в множитель скорости
        gameSpeed / 2f
}
