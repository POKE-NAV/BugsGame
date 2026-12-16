package com.example.bugsgame.data.repository

import com.example.bugsgame.data.local.GoldRateStorage
import com.example.bugsgame.data.remote.CbrMetalsApi
import com.example.bugsgame.data.remote.GoldXmlParser
import com.example.bugsgame.model.GoldRate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit

class GoldRateRepositoryTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun createRepository(
        storage: GoldRateStorage,
        nowMillis: () -> Long,
    ): GoldRateRepository {
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .build()
            .create(CbrMetalsApi::class.java)

        return GoldRateRepository(
            api = api,
            parser = GoldXmlParser(),
            storage = storage,
            nowMillis = nowMillis,
        )
    }

    @Test
    fun refreshFetchesParsesAndCachesGoldRate() = runBlocking {
        val fixedNow = 1_765_000_000_000L
        val xml = """
            <?xml version="1.0" encoding="windows-1251"?>
            <Metall FromDate="20261215" ToDate="20261216">
                <Record Date="15.12.2026" Code="1"><Buy>9753,47</Buy><Sell>9753,47</Sell></Record>
                <Record Date="16.12.2026" Code="1"><Buy>9800,10</Buy><Sell>9800,10</Sell></Record>
            </Metall>
        """.trimIndent()

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/xml; charset=windows-1251")
                .setBody(xml)
        )

        val storage = InMemoryGoldRateStorage()
        val repository = createRepository(storage) { fixedNow }

        val result = repository.refresh()

        assertTrue(result.isSuccess)
        val rate = result.getOrThrow()
        assertEquals(9800.10, rate.ratePerGram, 0.0001)
        assertEquals("16.12.2026", rate.date)
        assertEquals(fixedNow, rate.fetchedAtMillis)
        assertEquals(rate, storage.saved)
        assertEquals(rate, repository.goldRate.value)

        val request = server.takeRequest()
        assertEquals("/scripts/xml_metall.asp", request.requestUrl?.encodedPath)
        assertEquals(formatCbr(fixedNow), request.requestUrl?.queryParameter("date_req2"))
        assertEquals(
            formatCbr(fixedNow - 14L * 24L * 60L * 60L * 1000L),
            request.requestUrl?.queryParameter("date_req1"),
        )
    }

    @Test
    fun failedRefreshKeepsCachedRate() = runBlocking {
        val cached = GoldRate(
            ratePerGram = 9753.47,
            date = "15.12.2026",
            fetchedAtMillis = 1_700_000_000_000L,
        )
        val storage = InMemoryGoldRateStorage(initial = cached)
        val repository = createRepository(storage) { 1_765_000_000_000L }

        assertEquals(cached, repository.goldRate.value)

        server.enqueue(MockResponse().setResponseCode(500))

        val result = repository.refresh()

        assertTrue(result.isFailure)
        assertNotNull(repository.goldRate.value)
        assertEquals(cached, repository.goldRate.value)
        assertEquals(cached, storage.saved)
    }

    @Test
    fun loadsCachedRateFromStorageOnCreation() {
        val cached = GoldRate(
            ratePerGram = 10000.0,
            date = "16.12.2026",
            fetchedAtMillis = 123L,
        )
        val repository = createRepository(
            storage = InMemoryGoldRateStorage(initial = cached),
            nowMillis = { 1_765_000_000_000L },
        )

        assertEquals(cached, repository.goldRate.value)
    }

    private fun formatCbr(millis: Long): String =
        SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(millis))

    private class InMemoryGoldRateStorage(
        initial: GoldRate? = null,
    ) : GoldRateStorage {

        var saved: GoldRate? = initial
            private set

        override fun load(): GoldRate? = saved

        override fun save(rate: GoldRate) {
            saved = rate
        }
    }
}
