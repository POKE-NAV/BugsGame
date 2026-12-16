package com.example.bugsgame.di

import com.example.bugsgame.data.SettingsRepository
import com.example.bugsgame.data.local.BugsDatabase
import com.example.bugsgame.data.local.GoldRateStorage
import com.example.bugsgame.data.local.SharedPreferencesGoldRateStorage
import com.example.bugsgame.data.remote.CbrMetalsApi
import com.example.bugsgame.data.remote.GoldXmlParser
import com.example.bugsgame.data.repository.ActivePlayerStore
import com.example.bugsgame.data.repository.GameSessionRepository
import com.example.bugsgame.data.repository.GoldRateRepository
import com.example.bugsgame.data.repository.PlayerRepository
import com.example.bugsgame.ui.game.GameViewModel
import com.example.bugsgame.ui.records.RecordsViewModel
import com.example.bugsgame.ui.registration.RegistrationViewModel
import com.example.bugsgame.widget.GoldWidgetUpdater
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import retrofit2.Retrofit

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

    // Курс золота ЦБ: Retrofit + парсер XML + кэш
    single {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )
            .build()
    }
    single {
        Retrofit.Builder()
            .baseUrl(CbrMetalsApi.BASE_URL)
            .client(get())
            .build()
    }
    single { get<Retrofit>().create(CbrMetalsApi::class.java) }
    single { GoldXmlParser() }
    single<GoldRateStorage> { SharedPreferencesGoldRateStorage(androidContext()) }
    single {
        GoldRateRepository(
            api = get(),
            parser = get(),
            storage = get(),
        )
    }
    single { GoldWidgetUpdater(androidContext()) }

    // ViewModel
    viewModelOf(::RegistrationViewModel)
    viewModelOf(::GameViewModel)
    viewModelOf(::RecordsViewModel)
}
