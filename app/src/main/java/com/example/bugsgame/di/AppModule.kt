package com.example.bugsgame.di

import com.example.bugsgame.audio.SoundPlayer
import com.example.bugsgame.data.SettingsRepository
import com.example.bugsgame.data.local.BugsDatabase
import com.example.bugsgame.data.sensor.TiltSensorSource
import com.example.bugsgame.data.repository.ActivePlayerStore
import com.example.bugsgame.data.repository.GameSessionRepository
import com.example.bugsgame.data.repository.PlayerRepository
import com.example.bugsgame.ui.game.GameViewModel
import com.example.bugsgame.ui.records.RecordsViewModel
import com.example.bugsgame.ui.registration.RegistrationViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {

    // База данных и DAO
    single { BugsDatabase.getInstance(androidContext()) }
    single { get<BugsDatabase>().playerDao() }
    single { get<BugsDatabase>().gameSessionDao() }

    // Репозитории
    single { PlayerRepository(get()) }
    single { GameSessionRepository(get()) }
    single { ActivePlayerStore() }
    single { SettingsRepository.shared }

    // Датчик наклона и звуковые эффекты
    single { TiltSensorSource(androidContext()) }
    single { SoundPlayer(androidContext()) }

    // ViewModel
    viewModelOf(::RegistrationViewModel)
    viewModelOf(::GameViewModel)
    viewModelOf(::RecordsViewModel)
}
