package com.example.bugsgame.data.mapper

import com.example.bugsgame.data.local.entity.PlayerEntity
import com.example.bugsgame.model.Player
import java.time.LocalDate

fun PlayerEntity.toDomain(): Player = Player(
    id = id,
    fio = fio,
    gender = gender,
    course = course,
    birthDate = birthDateEpochDay?.let(LocalDate::ofEpochDay),
)

fun Player.toEntity(normalizedFio: String): PlayerEntity = PlayerEntity(
    id = id,
    fio = fio,
    normalizedFio = normalizedFio,
    gender = gender,
    course = course,
    birthDateEpochDay = birthDate?.toEpochDay(),
)
