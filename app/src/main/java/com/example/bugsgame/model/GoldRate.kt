package com.example.bugsgame.model
data class GoldRate(
    val ratePerGram: Double,        //Курс ЦБ
    val date: String,               //Дата котировки ЦБ в формате dd.MM.yyyy
    val fetchedAtMillis: Long,      //Когда курс был загружен
)
