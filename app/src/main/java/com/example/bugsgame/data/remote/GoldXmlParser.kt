package com.example.bugsgame.data.remote

import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.xml.sax.InputSource

class GoldXmlParser(
    private val charset: Charset = resolveCharset(),
) {

    fun parse(inputStream: InputStream): ParsedGoldRate? {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            // Отключаем DOCTYPE/XXE, если конкретная реализация парсера это поддерживает.
            runCatching {
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            }
        }

        val document = factory
            .newDocumentBuilder()
            .parse(InputSource(InputStreamReader(inputStream, charset)))

        val records = document.getElementsByTagName("Record")
        var best: ParsedGoldRate? = null
        var bestDateMillis = Long.MIN_VALUE

        for (index in 0 until records.length) {
            val record = records.item(index) as? Element ?: continue

            if (record.getAttribute("Code").trim() != GOLD_CODE) continue

            val date = record.getAttribute("Date").trim()
            val dateMillis = parseDateMillis(date) ?: continue
            if (dateMillis < bestDateMillis) continue

            val rate = parseRate(record) ?: continue

            bestDateMillis = dateMillis
            best = ParsedGoldRate(
                ratePerGram = rate,
                date = date,
            )
        }

        return best
    }

    private fun parseRate(record: Element): Double? {
        val raw = firstChildText(record, "Buy")
            ?: firstChildText(record, "Sell")
            ?: return null

        return raw
            .replace(',', '.')
            .replace(" ", "")
            .toDoubleOrNull()
    }

    private fun firstChildText(parent: Element, tagName: String): String? {
        val nodes = parent.getElementsByTagName(tagName)
        for (index in 0 until nodes.length) {
            val text = nodes.item(index).textContent?.trim()
            if (!text.isNullOrEmpty()) return text
        }
        return null
    }

    private fun parseDateMillis(value: String): Long? = runCatching {
        SimpleDateFormat(DATE_PATTERN, Locale.US)
            .apply { isLenient = false }
            .parse(value)
            ?.time
    }.getOrNull()

    data class ParsedGoldRate(
        val ratePerGram: Double,
        val date: String,
    )

    companion object {
        const val GOLD_CODE = "1"

        private const val DATE_PATTERN = "dd.MM.yyyy"

        private fun resolveCharset(): Charset = runCatching {
            if (Charset.isSupported("windows-1251")) {
                Charset.forName("windows-1251")
            } else {
                Charsets.UTF_8
            }
        }.getOrDefault(Charsets.UTF_8)
    }
}
