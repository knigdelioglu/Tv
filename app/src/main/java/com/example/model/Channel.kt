package com.example.model

import androidx.compose.runtime.Immutable

@Immutable
data class Channel(
    val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String?,
    val country: String,
    val categories: List<String>,
    val primaryCategory: String,
    val httpReferrer: String?,
    val userAgent: String?,
    val channelNumber: Int = 1,
)

@Immutable
data class CategoryItem(
    val key: String,
    val labelTr: String,
    val count: Int,
)

@Immutable
data class CountryOption(
    val code: String,
    val nameTr: String,
)

enum class DeviceFormFactor {
    TV,
    TABLET,
    PHONE,
}

enum class UiModePreference(val storageValue: String, val labelTr: String) {
    AUTO("auto", "Otomatik"),
    TV("tv", "Android TV"),
    TABLET("tablet", "Tablet"),
    PHONE("phone", "Telefon");

    companion object {
        fun fromStorage(value: String?): UiModePreference {
            return entries.firstOrNull { it.storageValue == value } ?: AUTO
        }
    }
}

enum class ThemeModePreference(val storageValue: String, val labelTr: String) {
    DARK("dark", "Gece"),
    LIGHT("light", "Gündüz"),
    SYSTEM("system", "Sistem");

    companion object {
        fun fromStorage(value: String?): ThemeModePreference {
            return entries.firstOrNull { it.storageValue == value } ?: DARK
        }
    }
}

object CategoryCatalog {
    const val KEY_ALL = "all"
    const val KEY_FAVORITES = "favorites"
    const val KEY_GENERAL = "general"

    private val turkishLabels = mapOf(
        KEY_ALL to "Tümü",
        KEY_FAVORITES to "Favoriler",
        "news" to "Haber",
        "sports" to "Spor",
        "documentary" to "Belgesel",
        "entertainment" to "Eğlence",
        "music" to "Müzik",
        "movies" to "Sinema",
        "series" to "Dizi",
        "kids" to "Çocuk",
        "animation" to "Animasyon",
        "general" to "Genel",
        "culture" to "Kültür",
        "education" to "Eğitim",
        "lifestyle" to "Yaşam",
        "business" to "Ekonomi",
        "comedy" to "Komedi",
        "cooking" to "Yemek",
        "family" to "Aile",
        "religious" to "Dini",
        "science" to "Bilim",
        "travel" to "Gezi",
        "weather" to "Hava Durumu",
        "classic" to "Klasik",
        "auto" to "Otomobil",
        "outdoor" to "Doğa",
        "shop" to "Alışveriş",
        "legislative" to "Meclis",
        "public" to "Kamu",
        "relax" to "Dinlendirici",
    )

    private val priorityOrder = listOf(
        "news",
        "sports",
        "documentary",
        "entertainment",
        "music",
        "movies",
        "series",
        "kids",
        "general",
        "culture",
        "education",
        "business",
        "lifestyle",
        "science",
        "religious",
    )

    fun labelFor(slug: String): String {
        val normalized = slug.lowercase().trim()
        return turkishLabels[normalized] ?: normalized.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase() else it.toString()
        }
    }

    fun sortPriority(slug: String): Int {
        val idx = priorityOrder.indexOf(slug.lowercase())
        return if (idx >= 0) idx else priorityOrder.size + 1
    }
}

object CountryCatalog {
    val supportedCountries: List<CountryOption> = listOf(
        CountryOption("TR", "Türkiye"),
        CountryOption("AZ", "Azerbaycan"),
        CountryOption("CY", "Kıbrıs"),
        CountryOption("DE", "Almanya"),
        CountryOption("GB", "Birleşik Krallık"),
        CountryOption("US", "ABD"),
        CountryOption("FR", "Fransa"),
        CountryOption("NL", "Hollanda"),
        CountryOption("IT", "İtalya"),
        CountryOption("ES", "İspanya"),
        CountryOption("GR", "Yunanistan"),
        CountryOption("BG", "Bulgaristan"),
        CountryOption("AT", "Avusturya"),
        CountryOption("CH", "İsviçre"),
        CountryOption("BE", "Belçika"),
        CountryOption("SE", "İsveç"),
        CountryOption("NO", "Norveç"),
        CountryOption("PL", "Polonya"),
        CountryOption("RO", "Romanya"),
        CountryOption("UA", "Ukrayna"),
        CountryOption("RU", "Rusya"),
        CountryOption("CA", "Kanada"),
        CountryOption("AU", "Avustralya"),
        CountryOption("JP", "Japonya"),
        CountryOption("KR", "Güney Kore"),
        CountryOption("BR", "Brezilya"),
        CountryOption("AR", "Arjantin"),
        CountryOption("AE", "Birleşik Arap Emirlikleri"),
        CountryOption("QA", "Katar"),
        CountryOption("SA", "Suudi Arabistan"),
    )

    fun labelFor(code: String): String {
        val upper = code.uppercase()
        return supportedCountries.firstOrNull { it.code == upper }?.nameTr ?: upper
    }
}
