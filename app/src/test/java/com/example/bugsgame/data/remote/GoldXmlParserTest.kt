package com.example.bugsgame.data.remote

import java.io.ByteArrayInputStream
import java.nio.charset.Charset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GoldXmlParserTest {

    private val parser = GoldXmlParser()

    private fun parse(xml: String) = parser.parse(
        ByteArrayInputStream(xml.toByteArray(Charset.forName("windows-1251")))
    )

    @Test
    fun picksLatestGoldRecordAndParsesCommaDecimal() {
        val xml = """
            <?xml version="1.0" encoding="windows-1251"?>
            <Metall FromDate="20261215" ToDate="20261216" name="Precious metals quotations">
                <Record Date="15.12.2026" Code="1"><Buy>9753,47</Buy><Sell>9753,47</Sell></Record>
                <Record Date="16.12.2026" Code="1"><Buy>9800,10</Buy><Sell>9800,10</Sell></Record>
                <Record Date="16.12.2026" Code="2"><Buy>116,62</Buy><Sell>116,62</Sell></Record>
                <Record Date="16.12.2026" Code="3"><Buy>3502,81</Buy><Sell>3502,81</Sell></Record>
            </Metall>
        """.trimIndent()

        val result = parse(xml)

        assertNotNull(result)
        assertEquals(9800.10, result!!.ratePerGram, 0.0001)
        assertEquals("16.12.2026", result.date)
    }

    @Test
    fun returnsNullWhenNoGoldRecord() {
        val xml = """
            <?xml version="1.0" encoding="windows-1251"?>
            <Metall FromDate="20261216" ToDate="20261216">
                <Record Date="16.12.2026" Code="2"><Buy>116,62</Buy><Sell>116,62</Sell></Record>
            </Metall>
        """.trimIndent()

        assertNull(parse(xml))
    }

    @Test
    fun fallsBackToSellWhenBuyIsMissing() {
        val xml = """
            <?xml version="1.0" encoding="windows-1251"?>
            <Metall FromDate="20261216" ToDate="20261216">
                <Record Date="16.12.2026" Code="1"><Sell>12345,67</Sell></Record>
            </Metall>
        """.trimIndent()

        val result = parse(xml)

        assertNotNull(result)
        assertEquals(12345.67, result!!.ratePerGram, 0.0001)
    }
}
