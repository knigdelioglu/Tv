package com.example.model

import java.util.Locale

/**
 * Türksat Kanal Güncelleme Sistemi (TKGS) standart kanal sıralaması.
 * Türkiye (TR) kanallarını Ulusal -> Haber/Ekonomi -> Spor -> Belgesel/Eğitim ->
 * Çocuk -> Müzik -> Dini -> Bölgesel/Yerel düzeninde sıralar.
 */
object TkgsChannelSorter {

    private val turkishLocale = Locale.forLanguageTag("tr")

    /**
     * Sıralı TKGS kanal grupları. Her alt liste aynı kanalın olası isim/ID varyasyonlarını içerir.
     */
    private val orderedTkgsAliases: List<List<String>> = listOf(
        // 1. Ulusal Ana Kanallar
        listOf("trt1", "trt1turkiye"),
        listOf("atv", "atvturkiye"),
        listOf("kanald"),
        listOf("startv", "star"),
        listOf("showtv", "show"),
        listOf("now", "nowtv", "fox", "foxtv"),
        listOf("tv8"),
        listOf("kanal7"),
        listOf("a2", "a2tv"),
        listOf("beyaztv", "beyaz"),
        listOf("teve2", "tv2"),
        listOf("360", "360tv", "tv360"),
        listOf("tlc", "tlctv"),
        listOf("dmax", "dmaxtv"),
        listOf("tv85", "tv8bucuk", "tv85spor"),
        listOf("cnbce"),
        listOf("trt2"),
        listOf("trtturk"),
        listOf("trtavaz"),
        listOf("trtkurdi", "trt6"),
        listOf("trtworld"),
        listOf("trtarabi"),
        listOf("ekoltv"),
        listOf("tytturk"),
        listOf("vavtv"),
        listOf("showmax"),
        listOf("showturk"),
        listOf("eurod"),
        listOf("eurostar"),
        listOf("atvavrupa"),
        listOf("kanal7avrupa"),
        listOf("tv8int"),
        listOf("tgrteu"),
        listOf("flashtv", "flashhaber", "flashhabertv"),

        // 2. Haber ve Ekonomi Kanalları
        listOf("trthaber"),
        listOf("ahaber"),
        listOf("cnnturk"),
        listOf("ntv"),
        listOf("haberturk", "haberturktv"),
        listOf("haberglobal"),
        listOf("tv100"),
        listOf("sozcutv", "szctv", "sozcu"),
        listOf("halktv"),
        listOf("ulketv"),
        listOf("24tv", "tv24", "kanal24", "24"),
        listOf("tgrthaber"),
        listOf("tvnet"),
        listOf("tele1"),
        listOf("krttv", "krt"),
        listOf("ulusalkanal", "ulusaltv"),
        listOf("akittv"),
        listOf("liderhaber", "liderhabertv"),
        listOf("bbnturk"),
        listOf("benguturk", "benguturktv"),
        listOf("kanalb"),
        listOf("tbmmtv", "tbmm"),
        listOf("bloomberght"),
        listOf("apara", "aparatv"),
        listOf("ekoturk", "ekoturktv"),
        listOf("anews"),

        // 3. Spor Kanalları
        listOf("trtspor"),
        listOf("trtsporyildiz", "trtspor2"),
        listOf("aspor"),
        listOf("htspor"),
        listOf("beinsportshaber"),
        listOf("sportstv"),
        listOf("tjktv"),
        listOf("taytv"),
        listOf("fbtv"),
        listOf("gstv"),
        listOf("bjktv"),

        // 4. Belgesel, Eğitim ve Yaşam Kanalları
        listOf("trtbelgesel"),
        listOf("tgrtbelgesel"),
        listOf("tarihtv"),
        listOf("yabantv"),
        listOf("ciftcitv"),
        listOf("agrotv"),
        listOf("berekettv"),
        listOf("trt3"),
        listOf("trteba", "ebatv"),
        listOf("trtebailkokul", "ebatvilkokul"),
        listOf("trtebaortaokul", "ebatvortaokul"),
        listOf("trtebalise", "ebatvlise"),

        // 5. Çocuk ve Aile Kanalları
        listOf("trtcocuk"),
        listOf("minikago"),
        listOf("minikacocuk"),
        listOf("cartoonnetwork"),
        listOf("spacetoon"),
        listOf("zaroktv"),

        // 6. Müzik Kanalları
        listOf("trtmuzik"),
        listOf("kralpoptv", "kralpop"),
        listOf("kraltv"),
        listOf("powerturktv", "powerturk"),
        listOf("powertv"),
        listOf("number1turk", "number1turktv", "nr1turk"),
        listOf("number1tv", "number1", "nr1tv"),
        listOf("dreamturk"),
        listOf("tmbtv"),
        listOf("muzikturk"),
        listOf("tatlisestv"),

        // 7. Dini Kanallar
        listOf("diyanettv", "trtdiyanet"),
        listOf("trtdiyanetcocuk", "diyanetcocuk"),
        listOf("semerkandtv"),
        listOf("dosttv"),
        listOf("lalegultv"),
        listOf("rehbertv"),
        listOf("hilaltv"),
        listOf("on4tv"),
        listOf("kudustv"),
        listOf("kontv"),

        // 8. KKTC ve Öne Çıkan Bölgesel Kanallar
        listOf("brt1"),
        listOf("brt2"),
        listOf("kibrisgenctv"),
        listOf("adatv"),
        listOf("meltemtv"),
        listOf("kadirgatv"),
        listOf("caytv"),
        listOf("mavikaradeniz", "mavikaradeniztv"),
    )

    private val aliasToRank: Map<String, Int> = buildMap {
        orderedTkgsAliases.forEachIndexed { index, aliases ->
            aliases.forEach { alias ->
                put(alias, index)
            }
        }
    }

    private val fallbackCategoryOrder: Map<String, Int> = mapOf(
        "general" to 0,
        "entertainment" to 1,
        "series" to 2,
        "movies" to 3,
        "comedy" to 4,
        "classic" to 5,
        "news" to 10,
        "business" to 11,
        "legislative" to 12,
        "weather" to 13,
        "sports" to 20,
        "outdoor" to 21,
        "auto" to 22,
        "documentary" to 30,
        "education" to 31,
        "science" to 32,
        "culture" to 33,
        "lifestyle" to 34,
        "cooking" to 35,
        "travel" to 36,
        "kids" to 40,
        "animation" to 41,
        "family" to 42,
        "music" to 50,
        "relax" to 51,
        "religious" to 60,
        "public" to 70,
        "shop" to 80,
    )

    private val trailingNoiseTokens = setOf(
        "hd",
        "fhd",
        "uhd",
        "4k",
        "sd",
        "hevc",
        "tr",
        "turkiye",
        "turkey",
        "live",
        "canli",
    )

    fun sortAndNumber(channels: List<Channel>): List<Channel> {
        val sorted = channels.sortedWith(
            compareBy<Channel> { if (it.country.equals("TR", ignoreCase = true)) 0 else 1 }
                .thenBy { tkgsRankFor(it) }
                .thenBy { fallbackCategoryOrder[it.primaryCategory.lowercase(Locale.US)] ?: 99 }
                .thenBy { if (it.country.equals("TR", ignoreCase = true)) "" else it.country }
                .thenBy { it.name.lowercase(turkishLocale) }
        )

        return sorted.mapIndexed { index, channel ->
            channel.copy(channelNumber = index + 1)
        }
    }

    internal fun tkgsRankFor(channel: Channel): Int {
        if (!channel.country.equals("TR", ignoreCase = true) &&
            !channel.country.equals("CY", ignoreCase = true)
        ) {
            return UNRANKED
        }

        // 1. Check normalized channel name
        val nameKey = normalizeToCanonicalKey(channel.name)
        aliasToRank[nameKey]?.let { return it }

        // 2. Check normalized iptv-org channel id (before ".tr" / ".cy" / "@SD")
        val idPrefix = channel.id
            .substringBefore("@")
            .substringBefore(".")
        val idKey = normalizeToCanonicalKey(idPrefix)
        aliasToRank[idKey]?.let { return it }

        return UNRANKED
    }

    internal fun normalizeToCanonicalKey(raw: String): String {
        val folded = foldTurkish(raw.lowercase(turkishLocale))
        val tokens = folded
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .toMutableList()

        // Strip trailing quality/country suffixes (e.g. "TRT 1 HD" -> "trt 1")
        while (tokens.size > 1 && tokens.last() in trailingNoiseTokens) {
            tokens.removeAt(tokens.lastIndex)
        }

        return tokens.joinToString(separator = "")
    }

    private fun foldTurkish(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                'ç' -> sb.append('c')
                'ğ' -> sb.append('g')
                'ı', 'î', 'í', 'ì' -> sb.append('i')
                'ö' -> sb.append('o')
                'ş' -> sb.append('s')
                'ü', 'û', 'ú' -> sb.append('u')
                'â', 'á' -> sb.append('a')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private const val UNRANKED = 10_000
}
