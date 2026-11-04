package com.example.bugsgame.data.mapper

import com.example.bugsgame.data.local.entity.RecordRow
import com.example.bugsgame.model.Difficulty
import com.example.bugsgame.model.ScoreRecord

fun RecordRow.toDomain(): ScoreRecord = ScoreRecord(
    id = id,
    playerName = playerName,
    score = score,
    hits = hits,
    misses = misses,
    difficulty = Difficulty.fromCode(difficulty),
    durationSeconds = durationSeconds,
    finishedAtEpochMillis = finishedAtEpochMillis,
)
