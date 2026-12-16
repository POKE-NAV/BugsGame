package com.example.bugsgame.data.local

import android.content.Context
import com.example.bugsgame.model.GoldRate

interface GoldRateStorage {
    fun load(): GoldRate?
    fun save(rate: GoldRate)
}

class SharedPreferencesGoldRateStorage(context: Context) : GoldRateStorage {

    private val preferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): GoldRate? {
        val rate = preferences.getString(KEY_RATE, null)?.toDoubleOrNull() ?: return null
        val date = preferences.getString(KEY_DATE, null) ?: return null
        val fetchedAt = preferences.getLong(KEY_FETCHED_AT, 0L)

        return GoldRate(
            ratePerGram = rate,
            date = date,
            fetchedAtMillis = fetchedAt,
        )
    }

    override fun save(rate: GoldRate) {
        preferences.edit()
            .putString(KEY_RATE, rate.ratePerGram.toString())
            .putString(KEY_DATE, rate.date)
            .putLong(KEY_FETCHED_AT, rate.fetchedAtMillis)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "gold_rate_cache"
        const val KEY_RATE = "rate_per_gram"
        const val KEY_DATE = "quote_date"
        const val KEY_FETCHED_AT = "fetched_at"
    }
}
