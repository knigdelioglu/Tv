package com.example.model

import androidx.compose.runtime.Immutable
import java.util.Locale

enum class ActiveMediaKind {
    TV,
    RADIO,
}

@Immutable
data class RadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String?,
    val tags: List<String>,
    val categoryKey: String,
    val genreLabelTr: String,
    val bitrate: Int = 0,
    val codec: String = "",
    val isReligious: Boolean = false,
    val votes: Int = 0,
    val stationNumber: Int = 1,
)

object RadioCategoryCatalog {
    const val KEY_ALL = "all"
    const val KEY_FAVORITES = "favorites"

    // General Turkish radio categories
    const val KEY_POP = "pop"
    const val KEY_NEWS = "news"
    const val KEY_ARABESK = "arabesk"
    const val KEY_TURKU = "turku"
    const val KEY_TSM = "tsm"
    const val KEY_NOSTALGIA = "nostalgia"
    const val KEY_ROCK = "rock"
    const val KEY_SPORTS = "sports"
    const val KEY_SLOW = "slow"
    const val KEY_GENERAL = "general"

    // Turkish religious radio sub-categories
    const val KEY_REL_QURAN = "rel_quran"
    const val KEY_REL_DIYANET = "rel_diyanet"
    const val KEY_REL_ILAHI = "rel_ilahi"
    const val KEY_REL_SOHBET = "rel_sohbet"

    private val labelMap = mapOf(
        KEY_ALL to "Tümü",
        KEY_FAVORITES to "Favoriler",
        KEY_POP to "Türkçe Pop",
        KEY_NEWS to "Haber",
        KEY_ARABESK to "Arabesk",
        KEY_TURKU to "Türkü / Halk",
        KEY_TSM to "Sanat Müziği",
        KEY_NOSTALGIA to "Nostalji",
        KEY_SLOW to "Slow",
        KEY_ROCK to "Rock",
        KEY_SPORTS to "Spor",
        KEY_GENERAL to "Genel",
        KEY_REL_QURAN to "Kur'an-ı Kerim",
        KEY_REL_DIYANET to "Diyanet",
        KEY_REL_ILAHI to "İlahi & Tasavvuf",
        KEY_REL_SOHBET to "Dini Sohbet",
    )

    private val generalPriority = listOf(
        KEY_POP,
        KEY_NEWS,
        KEY_SLOW,
        KEY_ARABESK,
        KEY_TURKU,
        KEY_TSM,
        KEY_NOSTALGIA,
        KEY_ROCK,
        KEY_SPORTS,
        KEY_GENERAL,
    )

    private val religiousPriority = listOf(
        KEY_REL_QURAN,
        KEY_REL_DIYANET,
        KEY_REL_ILAHI,
        KEY_REL_SOHBET,
    )

    fun labelFor(key: String): String = labelMap[key] ?: "Radyo"

    fun sortPriority(key: String, religious: Boolean): Int {
        val list = if (religious) religiousPriority else generalPriority
        val idx = list.indexOf(key)
        return if (idx >= 0) idx else list.size + 1
    }

    fun isReligiousStation(name: String, tags: List<String>): Boolean {
        val trLocale = Locale.forLanguageTag("tr")
        val lowerName = name.lowercase(trLocale)
        val lowerTags = tags.joinToString(" ").lowercase(trLocale)
        val combined = "$lowerName $lowerTags"

        val religiousKeywords = listOf(
            "diyanet",
            "kuran",
            "kur'an",
            "kur’an",
            "quran",
            "qur'an",
            "risalet",
            "ilahi",
            "tasavvuf",
            "islam",
            "islami",
            "islamic",
            "dini",
            "religious",
            "religion",
            "semerkand",
            "lalegul",
            "lalegül",
            "akra fm",
            "akrafm",
            "akra radyo",
            "erkam",
            "moral fm",
            "moralfm",
            "dost fm",
            "dostfm",
            "vav radyo",
            "bayram fm",
            "mesaj fm",
            "burc fm",
            "burç fm",
            "cagri fm",
            "çağrı fm",
            "marmara fm",
            "huzur pinari",
            "huzur pınarı",
            "mevlana",
            "dua ",
            "ezan",
            "hadis",
            "kudus",
            "kudüs",
            "medine",
            "mekke",
            "uhud",
            "ensar",
            "hikmet",
            "rahmet fm",
            "bereket fm",
            "feyz",
            "enderun",
            "ney ",
            "sunnah",
            "sünnet",
            "tefsir",
            "siyer",
            "vaaz",
        )
        return religiousKeywords.any { combined.contains(it) }
    }

    fun classifyReligiousCategory(name: String, tags: List<String>): String {
        val combined = "${name.lowercase(Locale.forLanguageTag("tr"))} ${tags.joinToString(" ").lowercase(Locale.forLanguageTag("tr"))}"
        return when {
            combined.contains("kuran") || combined.contains("kur'an") ||
                combined.contains("kur’an") || combined.contains("quran") ||
                combined.contains("hatim") || combined.contains("meal") -> KEY_REL_QURAN
            combined.contains("diyanet") || combined.contains("risalet") ||
                combined.contains("trt kur") -> KEY_REL_DIYANET
            combined.contains("ilahi") || combined.contains("tasavvuf") ||
                combined.contains("ney") || combined.contains("ezgi") ||
                combined.contains("mevlana") || combined.contains("enderun") -> KEY_REL_ILAHI
            else -> KEY_REL_SOHBET
        }
    }

    fun classifyGeneralCategory(name: String, tags: List<String>): String {
        val combined = "${name.lowercase(Locale.forLanguageTag("tr"))} ${tags.joinToString(" ").lowercase(Locale.forLanguageTag("tr"))}"
        return when {
            combined.contains("haber") || combined.contains("news") ||
                combined.contains("ntv") || combined.contains("cnn") ||
                combined.contains("tgrt") || combined.contains("ekonomi") ||
                combined.contains("talk") -> KEY_NEWS
            combined.contains("spor") || combined.contains("sport") ||
                combined.contains("lig radyo") || combined.contains("a spor") ||
                combined.contains("trt spor") -> KEY_SPORTS
            combined.contains("arabesk") || combined.contains("damar") ||
                combined.contains("fantazi") || combined.contains("kral fm") ||
                combined.contains("baba radyo") -> KEY_ARABESK
            combined.contains("türkü") || combined.contains("turku") ||
                combined.contains("halk") || combined.contains("folk") ||
                combined.contains("bağlama") || combined.contains("anadolu") -> KEY_TURKU
            combined.contains("sanat") || combined.contains("nağme") ||
                combined.contains("nagme") || combined.contains("tsm") ||
                combined.contains("alaturka") || combined.contains("fasıl") -> KEY_TSM
            combined.contains("nostalji") || combined.contains("nostalgia") ||
                combined.contains("retro") || combined.contains("90lar") ||
                combined.contains("80ler") || combined.contains("klasik") ||
                combined.contains("oldies") -> KEY_NOSTALGIA
            combined.contains("slow") || combined.contains("aşk") ||
                combined.contains("ask") || combined.contains("romantic") ||
                combined.contains("love") -> KEY_SLOW
            combined.contains("rock") || combined.contains("metal") ||
                combined.contains("alternatif") || combined.contains("indie") -> KEY_ROCK
            combined.contains("pop") || combined.contains("hit") ||
                combined.contains("top 40") || combined.contains("dance") ||
                combined.contains("fenomen") || combined.contains("power") ||
                combined.contains("joy") || combined.contains("süper") ||
                combined.contains("super") || combined.contains("alem") ||
                combined.contains("show") || combined.contains("metro") ||
                combined.contains("virgin") || combined.contains("kral") -> KEY_POP
            else -> KEY_GENERAL
        }
    }
}
