package com.example.bugsgame.data.repository

import com.example.bugsgame.data.local.GoldRateStorage
import com.example.bugsgame.data.remote.CbrMetalsApi
import com.example.bugsgame.data.remote.GoldXmlParser
import com.example.bugsgame.model.GoldRate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class GoldRateRepository(
    private val api: CbrMetalsApi,
    private val parser: GoldXmlParser,
    private val storage: GoldRateStorage,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {

    private val mutex = Mutex()

    private val _goldRate = MutableStateFlow(storage.load())
    val goldRate: StateFlow<GoldRate?> = _goldRate.asStateFlow()

    suspend fun refresh(): Result<GoldRate> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val dateToMillis = nowMillis()
                val dateFromMillis = dateToMillis - REQUEST_WINDOW_DAYS * DAY_MILLIS

                val responseBody = api.getMetalsXml(
                    dateFrom = formatCbrDate(dateFromMillis),
                    dateTo = formatCbrDate(dateToMillis),
                )

                responseBody.use { body ->
                    val parsed = parser.parse(body.byteStream())
                        ?: error("В ответе ЦБ не найдены данные по золоту")

                    val rate = GoldRate(
                        ratePerGram = parsed.ratePerGram,
                        date = parsed.date,
                        fetchedAtMillis = dateToMillis,
                    )

                    storage.save(rate)
                    _goldRate.value = rate
                    rate
                }
            }
        }
    }

    private companion object {
        const val REQUEST_WINDOW_DAYS = 14L
        const val DAY_MILLIS = 24L * 60L * 60L * 1000L
        const val CBR_DATE_PATTERN = "dd/MM/yyyy"

        fun formatCbrDate(millis: Long): String =
            SimpleDateFormat(CBR_DATE_PATTERN, Locale.US).format(Date(millis))
    }
}
