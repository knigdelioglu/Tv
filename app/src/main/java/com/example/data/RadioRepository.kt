package com.example.data

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import com.example.model.RadioCategoryCatalog
import com.example.model.RadioStation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.util.Locale

data class RadioLoadResult(
    val stations: List<RadioStation>,
    val cacheTimestampMillis: Long,
    val fromCache: Boolean,
)

class RadioRepository(
    context: Context,
    private val httpClient: OkHttpClient = IptvRepository.defaultHttpClient(),
) {
    private val cacheFile = File(context.applicationContext.filesDir, CACHE_FILE_NAME)

    suspend fun loadTurkishRadios(
        forceRefresh: Boolean = false,
    ): RadioLoadResult = withContext(Dispatchers.IO) {
        val existingCache = readCache()
        val now = System.currentTimeMillis()
        if (!forceRefresh &&
            existingCache != null &&
            existingCache.stations.isNotEmpty() &&
            (now - existingCache.timestampMillis) < CACHE_TTL_MS
        ) {
            return@withContext RadioLoadResult(
                stations = existingCache.stations,
                cacheTimestampMillis = existingCache.timestampMillis,
                fromCache = true,
            )
        }

        try {
            val fetched = fetchFromRadioBrowser()
            val savedAt = System.currentTimeMillis()
            if (fetched.isNotEmpty()) {
                writeCache(RadioCachePayload(timestampMillis = savedAt, stations = fetched))
            }
            RadioLoadResult(
                stations = fetched,
                cacheTimestampMillis = savedAt,
                fromCache = false,
            )
        } catch (e: Exception) {
            if (existingCache != null && existingCache.stations.isNotEmpty()) {
                RadioLoadResult(
                    stations = existingCache.stations,
                    cacheTimestampMillis = existingCache.timestampMillis,
                    fromCache = true,
                )
            } else {
                throw e
            }
        }
    }

    private suspend fun fetchFromRadioBrowser(): List<RadioStation> = coroutineScope {
        var lastError: Exception? = null
        for (baseUrl in RADIO_BROWSER_MIRRORS) {
            try {
                val allTrDeferred = async(Dispatchers.IO) {
                    fetchStationList(
                        "$baseUrl/json/stations/bycountrycodeexact/TR?hidebroken=true&order=votes&reverse=true&limit=280"
                    )
                }
                val islamDeferred = async(Dispatchers.IO) {
                    runCatching {
                        fetchStationList(
                            "$baseUrl/json/stations/search?countrycode=TR&tag=islam&hidebroken=true&order=votes&reverse=true&limit=80"
                        )
                    }.getOrDefault(emptyList())
                }
                val religiousDeferred = async(Dispatchers.IO) {
                    runCatching {
                        fetchStationList(
                            "$baseUrl/json/stations/search?countrycode=TR&tag=religious&hidebroken=true&order=votes&reverse=true&limit=80"
                        )
                    }.getOrDefault(emptyList())
                }
                val quranDeferred = async(Dispatchers.IO) {
                    runCatching {
                        fetchStationList(
                            "$baseUrl/json/stations/search?countrycode=TR&name=kuran&hidebroken=true&order=votes&reverse=true&limit=50"
                        )
                    }.getOrDefault(emptyList())
                }
                val diyanetDeferred = async(Dispatchers.IO) {
                    runCatching {
                        fetchStationList(
                            "$baseUrl/json/stations/search?countrycode=TR&name=diyanet&hidebroken=true&order=votes&reverse=true&limit=30"
                        )
                    }.getOrDefault(emptyList())
                }

                val mergedRaw = buildList {
                    addAll(allTrDeferred.await())
                    addAll(diyanetDeferred.await())
                    addAll(quranDeferred.await())
                    addAll(islamDeferred.await())
                    addAll(religiousDeferred.await())
                }

                if (mergedRaw.isNotEmpty()) {
                    return@coroutineScope normalizeAndSort(mergedRaw)
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IOException("Türk radyo istasyonları alınamadı.")
    }

    private fun fetchStationList(url: String): List<RawRadioStation> {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Radyo sunucusu yanıt vermedi (HTTP ${response.code})")
            }
            val body = response.body ?: throw IOException("Boş radyo yanıtı alındı")
            val result = mutableListOf<RawRadioStation>()
            JsonReader(
                BufferedReader(
                    InputStreamReader(body.byteStream(), StandardCharsets.UTF_8),
                    16 * 1024,
                )
            ).use { reader ->
                reader.isLenient = true
                if (reader.peek() != JsonToken.BEGIN_ARRAY) return emptyList()
                reader.beginArray()
                while (reader.hasNext()) {
                    parseRawStation(reader)?.let { result.add(it) }
                }
                reader.endArray()
            }
            return result
        }
    }

    private fun parseRawStation(reader: JsonReader): RawRadioStation? {
        var uuid: String? = null
        var name: String? = null
        var urlResolved: String? = null
        var urlFallback: String? = null
        var favicon: String? = null
        var tagsCsv: String? = null
        var bitrate = 0
        var codec = ""
        var votes = 0
        var clickCount = 0
        var lastCheckOk = 1

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "stationuuid" -> uuid = reader.nextStringOrNull()
                "name" -> name = reader.nextStringOrNull()
                "url_resolved" -> urlResolved = reader.nextStringOrNull()?.trim()
                "url" -> urlFallback = reader.nextStringOrNull()?.trim()
                "favicon" -> favicon = reader.nextStringOrNull()?.trim()
                "tags" -> tagsCsv = reader.nextStringOrNull()
                "bitrate" -> bitrate = reader.nextIntOrZero()
                "codec" -> codec = reader.nextStringOrNull().orEmpty().uppercase(Locale.US)
                "votes" -> votes = reader.nextIntOrZero()
                "clickcount" -> clickCount = reader.nextIntOrZero()
                "lastcheckok" -> lastCheckOk = reader.nextIntOrZero()
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        val resolved = urlResolved?.takeIf { isValidAudioUrl(it) }
            ?: urlFallback?.takeIf { isValidAudioUrl(it) }
            ?: return null
        val cleanName = name?.trim()?.replace(Regex("\\s+"), " ")
            ?.takeIf { it.length >= 2 } ?: return null

        if (lastCheckOk == 0) return null

        val tags = tagsCsv.orEmpty()
            .split(",")
            .map { it.trim().lowercase(Locale.forLanguageTag("tr")) }
            .filter { it.isNotEmpty() }
            .distinct()

        return RawRadioStation(
            id = uuid?.takeIf { it.isNotBlank() } ?: "radio_${resolved.hashCode()}",
            name = cleanName,
            streamUrl = resolved,
            logoUrl = favicon?.takeIf { isValidHttpUrl(it) },
            tags = tags,
            bitrate = bitrate,
            codec = codec,
            votes = votes,
            clickCount = clickCount,
        )
    }

    private fun normalizeAndSort(rawList: List<RawRadioStation>): List<RadioStation> {
        val byStreamUrl = LinkedHashMap<String, RawRadioStation>()
        val byNormalizedName = LinkedHashMap<String, RawRadioStation>()

        for (raw in rawList) {
            val urlKey = raw.streamUrl.lowercase(Locale.US).trimEnd('/')
            val existingByUrl = byStreamUrl[urlKey]
            if (existingByUrl == null || raw.qualityScore() > existingByUrl.qualityScore()) {
                byStreamUrl[urlKey] = raw
            }
        }

        for (raw in byStreamUrl.values) {
            val nameKey = raw.name.lowercase(Locale.forLanguageTag("tr"))
                .replace(Regex("[^a-zçğıöşü0-9]"), "")
            val existingByName = byNormalizedName[nameKey]
            if (existingByName == null || raw.qualityScore() > existingByName.qualityScore()) {
                byNormalizedName[nameKey] = raw
            }
        }

        val classified = byNormalizedName.values.map { raw ->
            val religious = RadioCategoryCatalog.isReligiousStation(raw.name, raw.tags)
            val categoryKey = if (religious) {
                RadioCategoryCatalog.classifyReligiousCategory(raw.name, raw.tags)
            } else {
                RadioCategoryCatalog.classifyGeneralCategory(raw.name, raw.tags)
            }
            RadioStation(
                id = raw.id,
                name = raw.name,
                streamUrl = raw.streamUrl,
                logoUrl = raw.logoUrl,
                tags = raw.tags,
                categoryKey = categoryKey,
                genreLabelTr = RadioCategoryCatalog.labelFor(categoryKey),
                bitrate = raw.bitrate,
                codec = raw.codec,
                isReligious = religious,
                votes = raw.votes + (raw.clickCount / 5),
            )
        }

        val generalSorted = classified
            .filter { !it.isReligious }
            .sortedWith(
                compareBy<RadioStation> { priorityRank(it.name, GENERAL_PRIORITY_KEYWORDS) }
                    .thenByDescending { it.votes }
                    .thenByDescending { it.bitrate }
                    .thenBy { it.name.lowercase(Locale.forLanguageTag("tr")) }
            )
            .mapIndexed { index, station -> station.copy(stationNumber = index + 1) }

        val religiousSorted = classified
            .filter { it.isReligious }
            .sortedWith(
                compareBy<RadioStation> { priorityRank(it.name, RELIGIOUS_PRIORITY_KEYWORDS) }
                    .thenByDescending { it.votes }
                    .thenByDescending { it.bitrate }
                    .thenBy { it.name.lowercase(Locale.forLanguageTag("tr")) }
            )
            .mapIndexed { index, station -> station.copy(stationNumber = index + 1) }

        return generalSorted + religiousSorted
    }

    private fun priorityRank(name: String, keywords: List<String>): Int {
        val lower = name.lowercase(Locale.forLanguageTag("tr"))
        val idx = keywords.indexOfFirst { lower.contains(it) }
        return if (idx >= 0) idx else keywords.size + 1
    }

    private fun readCache(): RadioCachePayload? {
        if (!cacheFile.exists() || cacheFile.length() == 0L) return null
        return try {
            JsonReader(
                BufferedReader(
                    InputStreamReader(FileInputStream(cacheFile), StandardCharsets.UTF_8)
                )
            ).use { reader ->
                var timestamp = 0L
                val stations = mutableListOf<RadioStation>()
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "timestamp" -> timestamp = reader.nextLong()
                        "stations" -> {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                readCachedStation(reader)?.let { stations.add(it) }
                            }
                            reader.endArray()
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                if (timestamp <= 0L || stations.isEmpty()) null
                else RadioCachePayload(timestampMillis = timestamp, stations = stations)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readCachedStation(reader: JsonReader): RadioStation? {
        var id = ""
        var name = ""
        var streamUrl = ""
        var logoUrl: String? = null
        val tags = mutableListOf<String>()
        var categoryKey = RadioCategoryCatalog.KEY_GENERAL
        var genreLabelTr = "Radyo"
        var bitrate = 0
        var codec = ""
        var isReligious = false
        var votes = 0
        var stationNumber = 1

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.nextStringOrNull().orEmpty()
                "name" -> name = reader.nextStringOrNull().orEmpty()
                "streamUrl" -> streamUrl = reader.nextStringOrNull().orEmpty()
                "logoUrl" -> logoUrl = reader.nextStringOrNull()
                "tags" -> {
                    if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            reader.nextStringOrNull()?.let { tags.add(it) }
                        }
                        reader.endArray()
                    } else {
                        reader.skipValue()
                    }
                }
                "categoryKey" -> categoryKey = reader.nextStringOrNull() ?: RadioCategoryCatalog.KEY_GENERAL
                "genreLabelTr" -> genreLabelTr = reader.nextStringOrNull() ?: "Radyo"
                "bitrate" -> bitrate = reader.nextIntOrZero()
                "codec" -> codec = reader.nextStringOrNull().orEmpty()
                "isReligious" -> isReligious = reader.nextBooleanOrFalse()
                "votes" -> votes = reader.nextIntOrZero()
                "stationNumber" -> stationNumber = reader.nextIntOrZero().coerceAtLeast(1)
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        if (id.isBlank() || name.isBlank() || !isValidAudioUrl(streamUrl)) return null
        return RadioStation(
            id = id,
            name = name,
            streamUrl = streamUrl,
            logoUrl = logoUrl,
            tags = tags,
            categoryKey = categoryKey,
            genreLabelTr = genreLabelTr,
            bitrate = bitrate,
            codec = codec,
            isReligious = isReligious,
            votes = votes,
            stationNumber = stationNumber,
        )
    }

    private fun writeCache(payload: RadioCachePayload) {
        val tempFile = File(cacheFile.parentFile, "$CACHE_FILE_NAME.tmp")
        try {
            JsonWriter(
                BufferedWriter(
                    OutputStreamWriter(FileOutputStream(tempFile), StandardCharsets.UTF_8)
                )
            ).use { writer ->
                writer.beginObject()
                writer.name("timestamp").value(payload.timestampMillis)
                writer.name("stations")
                writer.beginArray()
                payload.stations.forEach { station ->
                    writer.beginObject()
                    writer.name("id").value(station.id)
                    writer.name("name").value(station.name)
                    writer.name("streamUrl").value(station.streamUrl)
                    writer.name("logoUrl").value(station.logoUrl)
                    writer.name("tags")
                    writer.beginArray()
                    station.tags.forEach { writer.value(it) }
                    writer.endArray()
                    writer.name("categoryKey").value(station.categoryKey)
                    writer.name("genreLabelTr").value(station.genreLabelTr)
                    writer.name("bitrate").value(station.bitrate)
                    writer.name("codec").value(station.codec)
                    writer.name("isReligious").value(station.isReligious)
                    writer.name("votes").value(station.votes)
                    writer.name("stationNumber").value(station.stationNumber)
                    writer.endObject()
                }
                writer.endArray()
                writer.endObject()
            }
            if (cacheFile.exists()) {
                cacheFile.delete()
            }
            tempFile.renameTo(cacheFile)
        } catch (_: Exception) {
            tempFile.delete()
        }
    }

    private fun isValidAudioUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val lower = url.lowercase(Locale.US)
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) return false
        // Skip playlist wrapper files that ExoPlayer cannot play directly as audio
        if (lower.endsWith(".pls") || lower.endsWith(".asx") || lower.endsWith(".xspf")) return false
        return true
    }

    private fun isValidHttpUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val lower = url.lowercase(Locale.US)
        return lower.startsWith("https://") || lower.startsWith("http://")
    }

    private fun JsonReader.nextStringOrNull(): String? {
        return when (peek()) {
            JsonToken.NULL -> {
                nextNull()
                null
            }
            JsonToken.STRING, JsonToken.NUMBER -> nextString()
            else -> {
                skipValue()
                null
            }
        }
    }

    private fun JsonReader.nextBooleanOrFalse(): Boolean {
        return when (peek()) {
            JsonToken.BOOLEAN -> nextBoolean()
            JsonToken.NULL -> {
                nextNull()
                false
            }
            else -> {
                skipValue()
                false
            }
        }
    }

    private fun JsonReader.nextIntOrZero(): Int {
        return when (peek()) {
            JsonToken.NUMBER -> try {
                nextInt()
            } catch (_: Exception) {
                nextDouble().toInt()
            }
            JsonToken.NULL -> {
                nextNull()
                0
            }
            else -> {
                skipValue()
                0
            }
        }
    }

    private data class RawRadioStation(
        val id: String,
        val name: String,
        val streamUrl: String,
        val logoUrl: String?,
        val tags: List<String>,
        val bitrate: Int,
        val codec: String,
        val votes: Int,
        val clickCount: Int,
    ) {
        fun qualityScore(): Int {
            var score = votes * 3 + clickCount
            if (streamUrl.startsWith("https://", ignoreCase = true)) score += 60
            if (bitrate >= 128) score += 40
            if (codec == "AAC" || codec == "AAC+" || codec == "MP3") score += 25
            if (!logoUrl.isNullOrBlank()) score += 15
            return score
        }
    }

    private data class RadioCachePayload(
        val timestampMillis: Long,
        val stations: List<RadioStation>,
    )

    companion object {
        private val RADIO_BROWSER_MIRRORS = listOf(
            "https://de1.api.radio-browser.info",
            "https://fi1.api.radio-browser.info",
            "https://at1.api.radio-browser.info",
        )
        private const val USER_AGENT = "TV-IPTV-Android/1.0"
        private const val CACHE_FILE_NAME = "radio_stations_tr_cache.json"
        private const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L

        private val GENERAL_PRIORITY_KEYWORDS = listOf(
            "trt fm",
            "trt türkü",
            "trt nağme",
            "trt haber",
            "trt radyo 1",
            "trt radyo 3",
            "kral fm",
            "kral pop",
            "powertürk",
            "power türk",
            "joytürk",
            "joy türk",
            "süper fm",
            "super fm",
            "alem fm",
            "show radyo",
            "radyo fenomen",
            "radyo d",
            "slow türk",
            "slowtürk",
            "best fm",
            "metro fm",
            "ntv radyo",
            "a haber radyo",
            "cnn türk radyo",
            "baba radyo",
            "radyo 7",
            "radyo seymen",
            "pal nostalji",
        )

        private val RELIGIOUS_PRIORITY_KEYWORDS = listOf(
            "diyanet kur",
            "diyanet radyo",
            "diyanet risalet",
            "trt kur",
            "vav radyo",
            "akra",
            "semerkand",
            "lalegül",
            "lalegul",
            "erkam",
            "moral fm",
            "dost fm",
            "bayram fm",
            "mesaj fm",
            "huzur pınarı",
            "ilahi",
            "tasavvuf",
            "kuran",
            "kur'an",
        )
    }
}
