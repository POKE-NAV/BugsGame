package com.example.bugsgame.widget

import android.content.Context
import com.example.bugsgame.model.GoldRate

class GoldWidgetUpdater(context: Context) {

    private val appContext = context.applicationContext

    fun updateAll(rate: GoldRate?) {
        GoldBallWidgetProvider.updateAll(appContext, rate)
    }
}
