package com.example

import com.example.model.Channel
import com.example.model.TkgsChannelSorter
import org.junit.Assert.assertEquals
import org.junit.Test

class TkgsChannelSorterTest {

    private fun testChannel(
        id: String,
        name: String,
        country: String = "TR",
        category: String = "general",
    ): Channel = Channel(
        id = id,
        name = name,
        streamUrl = "https://example.com/$id.m3u8",
        logoUrl = null,
        country = country,
        categories = listOf(category),
        primaryCategory = category,
        httpReferrer = null,
        userAgent = null,
    )

    @Test
    fun `sorts turkish channels in TKGS order and numbers sequentially`() {
        val input = listOf(
            testChannel("TRTBelgesel.tr", "TRT Belgesel", category = "documentary"),
            testChannel("VatanTV.tr", "Vatan TV", category = "general"),
            testChannel("TRTSpor.tr", "TRT Spor HD", category = "sports"),
            testChannel("CNNTurk.tr", "CNN Türk", category = "news"),
            testChannel("TRTCocuk.tr", "TRT Çocuk", category = "kids"),
            testChannel("TV8.tr", "TV8 HD"),
            testChannel("NOW.tr", "NOW TV"),
            testChannel("ShowTV.tr", "Show TV"),
            testChannel("StarTV.tr", "Star TV HD"),
            testChannel("KanalD.tr", "Kanal D"),
            testChannel("ATV.tr", "ATV HD"),
            testChannel("TRT1.tr", "TRT 1"),
            testChannel("TRTHaber.tr", "TRT Haber", category = "news"),
            testChannel("AHaber.tr", "A Haber", category = "news"),
            testChannel("ZDF.de", "ZDF", country = "DE", category = "general"),
        )

        val sorted = TkgsChannelSorter.sortAndNumber(input)

        assertEquals(
            listOf(
                "TRT 1",
                "ATV HD",
                "Kanal D",
                "Star TV HD",
                "Show TV",
                "NOW TV",
                "TV8 HD",
                "TRT Haber",
                "A Haber",
                "CNN Türk",
                "TRT Spor HD",
                "TRT Belgesel",
                "TRT Çocuk",
                "Vatan TV",
                "ZDF",
            ),
            sorted.map { it.name },
        )
        assertEquals((1..sorted.size).toList(), sorted.map { it.channelNumber })
    }
}
