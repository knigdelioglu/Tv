package com.example.data

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import com.example.model.CategoryCatalog
import com.example.model.Channel
import com.example.model.TkgsChannelSorter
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
import java.util.concurrent.TimeUnit

data class RepoVersionInfo(
    val streamsSignature: String? = null,
    val channelsSignature: String? = null,
    val commitSha: String? = null,
    val commitDateIso: String? = null,
    val commitMessage: String? = null,
    val lastModifiedHeader: String? = null,
) {
    val shortSha: String?
        get() = commitSha?.take(7)

    fun hasAnyMetadata(): Boolean {
        return !streamsSignature.isNullOrBlank() ||
            !channelsSignature.isNullOrBlank() ||
            !commitSha.isNullOrBlank() ||
            !lastModifiedHeader.isNullOrBlank()
    }
}

sealed interface RepoUpdateStatus {
    data object Idle : RepoUpdateStatus
    data object Checking : RepoUpdateStatus
    data class UpToDate(val remoteInfo: RepoVersionInfo) : RepoUpdateStatus
    data class UpdateAvailable(
        val localInfo: RepoVersionInfo?,
        val remoteInfo: RepoVersionInfo,
    ) : RepoUpdateStatus
    data class Error(val message: String) : RepoUpdateStatus
}

data class ChannelsLoadResult(
    val channels: List<Channel>,
    val cacheTimestampMillis: Long,
    val fromCache: Boolean,
    val versionInfo: RepoVersionInfo?,
)

class IptvRepository(
    context: Context,
    private val httpClient: OkHttpClient = defaultHttpClient(),
) {
    private val cacheFile = File(context.applicationContext.filesDir, CACHE_FILE_NAME)

    suspend fun loadChannels(
        selectedCountries: Set<String>,
        forceRefresh: Boolean = false,
    ): ChannelsLoadResult = withContext(Dispatchers.IO) {
        val normalizedCountries = selectedCountries
            .map { it.uppercase(Locale.US) }
            .filter { it.isNotBlank() }
            .toSet()
            .ifEmpty { setOf("TR") }

        val existingCache = readCache()
        val now = System.currentTimeMillis()
        if (!forceRefresh &&
            existingCache != null &&
            existingCache.countries == normalizedCountries &&
            existingCache.channels.isNotEmpty() &&
            (now - existingCache.timestampMillis) < CACHE_TTL_MS
        ) {
            return@withContext ChannelsLoadResult(
                channels = TkgsChannelSorter.sortAndNumber(existingCache.channels),
                cacheTimestampMillis = existingCache.timestampMillis,
                fromCache = true,
                versionInfo = existingCache.versionInfo,
            )
        }

        try {
            val fetched = fetchFromNetwork(normalizedCountries)
            val savedAt = System.currentTimeMillis()
            if (fetched.channels.isNotEmpty()) {
                writeCache(
                    CachePayload(
                        timestampMillis = savedAt,
                        countries = normalizedCountries,
                        channels = fetched.channels,
                        versionInfo = fetched.versionInfo,
                    )
                )
            }
            ChannelsLoadResult(
                channels = fetched.channels,
                cacheTimestampMillis = savedAt,
                fromCache = false,
                versionInfo = fetched.versionInfo,
            )
        } catch (e: Exception) {
            // Fall back to stale cache for the same countries if network is unavailable
            if (existingCache != null &&
                existingCache.countries == normalizedCountries &&
                existingCache.channels.isNotEmpty()
            ) {
                ChannelsLoadResult(
                    channels = TkgsChannelSorter.sortAndNumber(existingCache.channels),
                    cacheTimestampMillis = existingCache.timestampMillis,
                    fromCache = true,
                    versionInfo = existingCache.versionInfo,
                )
            } else {
                throw e
            }
        }
    }

    suspend fun checkForRepoUpdate(): RepoUpdateStatus = withContext(Dispatchers.IO) {
        try {
            val localInfo = readCache()?.versionInfo
            val remoteInfo = fetchRemoteVersionInfo()

            if (!remoteInfo.hasAnyMetadata()) {
                return@withContext RepoUpdateStatus.Error(
                    "GitHub deposu sürüm bilgisi alınamadı."
                )
            }

            if (localInfo == null || !localInfo.hasAnyMetadata()) {
                return@withContext RepoUpdateStatus.UpdateAvailable(
                    localInfo = localInfo,
                    remoteInfo = remoteInfo,
                )
            }

            val hasUpdate = when {
                !remoteInfo.commitSha.isNullOrBlank() && !localInfo.commitSha.isNullOrBlank() ->
                    remoteInfo.commitSha != localInfo.commitSha
                !remoteInfo.streamsSignature.isNullOrBlank() && !localInfo.streamsSignature.isNullOrBlank() ->
                    remoteInfo.streamsSignature != localInfo.streamsSignature ||
                        (!remoteInfo.channelsSignature.isNullOrBlank() &&
                            !localInfo.channelsSignature.isNullOrBlank() &&
                            remoteInfo.channelsSignature != localInfo.channelsSignature)
                !remoteInfo.lastModifiedHeader.isNullOrBlank() && !localInfo.lastModifiedHeader.isNullOrBlank() ->
                    remoteInfo.lastModifiedHeader != localInfo.lastModifiedHeader
                else -> false
            }

            if (hasUpdate) {
                RepoUpdateStatus.UpdateAvailable(
                    localInfo = localInfo,
                    remoteInfo = remoteInfo,
                )
            } else {
                RepoUpdateStatus.UpToDate(remoteInfo = remoteInfo)
            }
        } catch (e: Exception) {
            val msg = if (e.message?.contains("HTTP") == true) {
                "GitHub deposu kontrol edilemedi (${e.message})."
            } else {
                "GitHub deposuna bağlanılamadı. İnternet bağlantınızı kontrol edin."
            }
            RepoUpdateStatus.Error(msg)
        }
    }

    private suspend fun fetchRemoteVersionInfo(): RepoVersionInfo = coroutineScope {
        val streamsHeadDeferred = async(Dispatchers.IO) { fetchHeadMetadata(URL_STREAMS) }
        val channelsHeadDeferred = async(Dispatchers.IO) { fetchHeadMetadata(URL_CHANNELS) }
        val githubCommitDeferred = async(Dispatchers.IO) { fetchLatestGithubCommitOrNull() }

        val streamsMeta = streamsHeadDeferred.await()
        val channelsMeta = channelsHeadDeferred.await()
        val commitMeta = githubCommitDeferred.await()

        RepoVersionInfo(
            streamsSignature = streamsMeta?.signature,
            channelsSignature = channelsMeta?.signature,
            commitSha = commitMeta?.sha,
            commitDateIso = commitMeta?.dateIso,
            commitMessage = commitMeta?.message,
            lastModifiedHeader = streamsMeta?.lastModified ?: channelsMeta?.lastModified,
        )
    }

    private fun fetchHeadMetadata(url: String): HeadMetadata? {
        val request = Request.Builder()
            .url(url)
            .head()
            .header("User-Agent", USER_AGENT_HEADER)
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            val etag = response.header("ETag")?.trim()?.takeIf { it.isNotEmpty() }
            val lastModified = response.header("Last-Modified")?.trim()?.takeIf { it.isNotEmpty() }
            val signature = etag ?: lastModified
            return HeadMetadata(signature = signature, lastModified = lastModified)
        }
    }

    private fun fetchLatestGithubCommitOrNull(): GithubCommitMeta? {
        return try {
            val request = Request.Builder()
                .url(URL_GITHUB_LATEST_COMMIT)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", USER_AGENT_HEADER)
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body ?: return null
                JsonReader(
                    BufferedReader(
                        InputStreamReader(body.byteStream(), StandardCharsets.UTF_8)
                    )
                ).use { reader ->
                    reader.isLenient = true
                    if (reader.peek() != JsonToken.BEGIN_ARRAY) return null
                    reader.beginArray()
                    var meta: GithubCommitMeta? = null
                    if (reader.hasNext()) {
                        var sha: String? = null
                        var dateIso: String? = null
                        var message: String? = null

                        reader.beginObject()
                        while (reader.hasNext()) {
                            when (reader.nextName()) {
                                "sha" -> sha = reader.nextStringOrNull()
                                "commit" -> {
                                    if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                                        reader.beginObject()
                                        while (reader.hasNext()) {
                                            when (reader.nextName()) {
                                                "message" -> {
                                                    message = reader.nextStringOrNull()
                                                        ?.lineSequence()
                                                        ?.firstOrNull()
                                                        ?.trim()
                                                }
                                                "committer", "author" -> {
                                                    if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                                                        reader.beginObject()
                                                        while (reader.hasNext()) {
                                                            when (reader.nextName()) {
                                                                "date" -> {
                                                                    val parsedDate = reader.nextStringOrNull()
                                                                    if (dateIso == null) {
                                                                        dateIso = parsedDate
                                                                    }
                                                                }
                                                                else -> reader.skipValue()
                                                            }
                                                        }
                                                        reader.endObject()
                                                    } else {
                                                        reader.skipValue()
                                                    }
                                                }
                                                else -> reader.skipValue()
                                            }
                                        }
                                        reader.endObject()
                                    } else {
                                        reader.skipValue()
                                    }
                                }
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()
                        if (!sha.isNullOrBlank()) {
                            meta = GithubCommitMeta(sha = sha, dateIso = dateIso, message = message)
                        }
                    }
                    meta
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun fetchFromNetwork(countries: Set<String>): NetworkFetchResult = coroutineScope {
        val commitDeferred = async(Dispatchers.IO) { fetchLatestGithubCommitOrNull() }

        // Step 1: Stream channels.json and retain only channels matching selected countries
        val channelsResult = fetchFilteredChannels(countries)
        val channelMetaById = channelsResult.data
        if (channelMetaById.isEmpty()) {
            val commitMeta = commitDeferred.await()
            return@coroutineScope NetworkFetchResult(
                channels = emptyList(),
                versionInfo = RepoVersionInfo(
                    channelsSignature = channelsResult.headMetadata.signature,
                    commitSha = commitMeta?.sha,
                    commitDateIso = commitMeta?.dateIso,
                    commitMessage = commitMeta?.message,
                    lastModifiedHeader = channelsResult.headMetadata.lastModified,
                ),
            )
        }

        val allowedIds = channelMetaById.keys

        // Step 2: Stream streams.json and logos.json concurrently, retaining only matching channel IDs
        val streamsDeferred = async(Dispatchers.IO) { fetchMatchingStreams(allowedIds) }
        val logosDeferred = async(Dispatchers.IO) { fetchMatchingLogos(allowedIds) }

        val streamsResult = streamsDeferred.await()
        val logosByChannelId = logosDeferred.await()
        val commitMeta = commitDeferred.await()

        val streamsByChannelId = streamsResult.data

        val unsorted = channelMetaById.values
            .mapNotNull { meta ->
                val bestStream = streamsByChannelId[meta.id] ?: return@mapNotNull null
                val categories = meta.categories.ifEmpty { listOf(CategoryCatalog.KEY_GENERAL) }
                Channel(
                    id = meta.id,
                    name = meta.name,
                    streamUrl = bestStream.url,
                    logoUrl = logosByChannelId[meta.id],
                    country = meta.country,
                    categories = categories,
                    primaryCategory = categories.first(),
                    httpReferrer = bestStream.httpReferrer,
                    userAgent = bestStream.userAgent,
                )
            }

        val numbered = TkgsChannelSorter.sortAndNumber(unsorted)

        NetworkFetchResult(
            channels = numbered,
            versionInfo = RepoVersionInfo(
                streamsSignature = streamsResult.headMetadata.signature,
                channelsSignature = channelsResult.headMetadata.signature,
                commitSha = commitMeta?.sha,
                commitDateIso = commitMeta?.dateIso,
                commitMessage = commitMeta?.message,
                lastModifiedHeader = streamsResult.headMetadata.lastModified
                    ?: channelsResult.headMetadata.lastModified,
            ),
        )
    }

    private fun fetchFilteredChannels(countries: Set<String>): StreamedResponse<Map<String, RawChannelMeta>> {
        val result = LinkedHashMap<String, RawChannelMeta>()
        val headMeta = executeJsonStream(URL_CHANNELS) { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                var id: String? = null
                var name: String? = null
                var country: String? = null
                var isNsfw = false
                var closed: String? = null
                val categories = mutableListOf<String>()

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "id" -> id = reader.nextStringOrNull()
                        "name" -> name = reader.nextStringOrNull()
                        "country" -> country = reader.nextStringOrNull()?.uppercase(Locale.US)
                        "is_nsfw" -> isNsfw = reader.nextBooleanOrFalse()
                        "closed" -> closed = reader.nextStringOrNull()
                        "categories" -> {
                            if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    reader.nextStringOrNull()
                                        ?.lowercase(Locale.US)
                                        ?.trim()
                                        ?.takeIf { it.isNotEmpty() }
                                        ?.let { categories.add(it) }
                                }
                                reader.endArray()
                            } else {
                                reader.skipValue()
                            }
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()

                if (!id.isNullOrBlank() &&
                    !name.isNullOrBlank() &&
                    country != null &&
                    country in countries &&
                    !isNsfw &&
                    closed.isNullOrBlank()
                ) {
                    result[id] = RawChannelMeta(
                        id = id,
                        name = name.trim(),
                        country = country,
                        categories = categories.distinct(),
                    )
                }
            }
            reader.endArray()
        }
        return StreamedResponse(result, headMeta)
    }

    private fun fetchMatchingStreams(allowedChannelIds: Set<String>): StreamedResponse<Map<String, RawStream>> {
        val bestStreams = HashMap<String, RawStream>()
        val headMeta = executeJsonStream(URL_STREAMS) { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                var channelId: String? = null
                var url: String? = null
                var httpReferrer: String? = null
                var userAgent: String? = null
                var quality: String? = null

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "channel" -> channelId = reader.nextStringOrNull()
                        "url" -> url = reader.nextStringOrNull()?.trim()
                        "http_referrer", "referrer" -> {
                            val value = reader.nextStringOrNull()?.trim()
                            if (!value.isNullOrEmpty()) {
                                httpReferrer = value
                            }
                        }
                        "user_agent" -> {
                            val value = reader.nextStringOrNull()?.trim()
                            if (!value.isNullOrEmpty()) {
                                userAgent = value
                            }
                        }
                        "quality" -> quality = reader.nextStringOrNull()?.trim()
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()

                if (channelId != null &&
                    channelId in allowedChannelIds &&
                    isValidStreamUrl(url)
                ) {
                    val candidate = RawStream(
                        url = url!!,
                        httpReferrer = httpReferrer,
                        userAgent = userAgent,
                        score = scoreStream(url, quality),
                    )
                    val existing = bestStreams[channelId]
                    if (existing == null || candidate.score > existing.score) {
                        bestStreams[channelId] = candidate
                    }
                }
            }
            reader.endArray()
        }
        return StreamedResponse(bestStreams, headMeta)
    }

    private fun fetchMatchingLogos(allowedChannelIds: Set<String>): Map<String, String> {
        val bestLogos = HashMap<String, ScoredLogo>()
        executeJsonStream(URL_LOGOS) { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                var channelId: String? = null
                var url: String? = null
                var format: String? = null
                var width = 0

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "channel" -> channelId = reader.nextStringOrNull()
                        "url" -> url = reader.nextStringOrNull()?.trim()
                        "format" -> format = reader.nextStringOrNull()?.uppercase(Locale.US)
                        "width" -> width = reader.nextIntOrZero()
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()

                if (channelId != null &&
                    channelId in allowedChannelIds &&
                    isValidHttpUrl(url)
                ) {
                    val score = scoreLogo(url!!, format, width)
                    val existing = bestLogos[channelId]
                    if (existing == null || score > existing.score) {
                        bestLogos[channelId] = ScoredLogo(url = url, score = score)
                    }
                }
            }
            reader.endArray()
        }
        return bestLogos.mapValues { it.value.url }
    }

    private fun executeJsonStream(url: String, block: (JsonReader) -> Unit): HeadMetadata {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT_HEADER)
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Sunucu yanıt vermedi (HTTP ${response.code})")
            }
            val etag = response.header("ETag")?.trim()?.takeIf { it.isNotEmpty() }
            val lastModified = response.header("Last-Modified")?.trim()?.takeIf { it.isNotEmpty() }
            val body = response.body ?: throw IOException("Boş yanıt alındı")
            JsonReader(
                BufferedReader(
                    InputStreamReader(body.byteStream(), StandardCharsets.UTF_8),
                    16 * 1024,
                )
            ).use { reader ->
                reader.isLenient = true
                block(reader)
            }
            return HeadMetadata(signature = etag ?: lastModified, lastModified = lastModified)
        }
    }

    private fun readCache(): CachePayload? {
        if (!cacheFile.exists() || cacheFile.length() == 0L) return null
        return try {
            JsonReader(
                BufferedReader(
                    InputStreamReader(FileInputStream(cacheFile), StandardCharsets.UTF_8)
                )
            ).use { reader ->
                var timestamp = 0L
                val countries = mutableSetOf<String>()
                val channels = mutableListOf<Channel>()
                var versionInfo: RepoVersionInfo? = null

                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "timestamp" -> timestamp = reader.nextLong()
                        "versionInfo" -> versionInfo = readVersionInfo(reader)
                        "countries" -> {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                reader.nextStringOrNull()?.uppercase(Locale.US)?.let {
                                    countries.add(it)
                                }
                            }
                            reader.endArray()
                        }
                        "channels" -> {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                readCachedChannel(reader)?.let { channels.add(it) }
                            }
                            reader.endArray()
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()

                if (timestamp <= 0L || countries.isEmpty()) null
                else CachePayload(timestamp, countries, channels, versionInfo)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readVersionInfo(reader: JsonReader): RepoVersionInfo? {
        if (reader.peek() == JsonToken.NULL) {
            reader.nextNull()
            return null
        }
        var streamsSignature: String? = null
        var channelsSignature: String? = null
        var commitSha: String? = null
        var commitDateIso: String? = null
        var commitMessage: String? = null
        var lastModifiedHeader: String? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "streamsSignature" -> streamsSignature = reader.nextStringOrNull()
                "channelsSignature" -> channelsSignature = reader.nextStringOrNull()
                "commitSha" -> commitSha = reader.nextStringOrNull()
                "commitDateIso" -> commitDateIso = reader.nextStringOrNull()
                "commitMessage" -> commitMessage = reader.nextStringOrNull()
                "lastModifiedHeader" -> lastModifiedHeader = reader.nextStringOrNull()
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return RepoVersionInfo(
            streamsSignature = streamsSignature,
            channelsSignature = channelsSignature,
            commitSha = commitSha,
            commitDateIso = commitDateIso,
            commitMessage = commitMessage,
            lastModifiedHeader = lastModifiedHeader,
        )
    }

    private fun readCachedChannel(reader: JsonReader): Channel? {
        var id = ""
        var name = ""
        var streamUrl = ""
        var logoUrl: String? = null
        var country = "TR"
        val categories = mutableListOf<String>()
        var primaryCategory = CategoryCatalog.KEY_GENERAL
        var httpReferrer: String? = null
        var userAgent: String? = null
        var channelNumber = 1

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.nextStringOrNull().orEmpty()
                "name" -> name = reader.nextStringOrNull().orEmpty()
                "streamUrl" -> streamUrl = reader.nextStringOrNull().orEmpty()
                "logoUrl" -> logoUrl = reader.nextStringOrNull()
                "country" -> country = reader.nextStringOrNull() ?: "TR"
                "categories" -> {
                    if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            reader.nextStringOrNull()?.let { categories.add(it) }
                        }
                        reader.endArray()
                    } else {
                        reader.skipValue()
                    }
                }
                "primaryCategory" -> primaryCategory = reader.nextStringOrNull() ?: CategoryCatalog.KEY_GENERAL
                "httpReferrer" -> httpReferrer = reader.nextStringOrNull()
                "userAgent" -> userAgent = reader.nextStringOrNull()
                "channelNumber" -> channelNumber = reader.nextIntOrZero().coerceAtLeast(1)
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        if (id.isBlank() || name.isBlank() || !isValidStreamUrl(streamUrl)) return null
        val finalCategories = categories.ifEmpty { listOf(primaryCategory) }
        return Channel(
            id = id,
            name = name,
            streamUrl = streamUrl,
            logoUrl = logoUrl,
            country = country,
            categories = finalCategories,
            primaryCategory = primaryCategory,
            httpReferrer = httpReferrer,
            userAgent = userAgent,
            channelNumber = channelNumber,
        )
    }

    private fun writeCache(payload: CachePayload) {
        val tempFile = File(cacheFile.parentFile, "$CACHE_FILE_NAME.tmp")
        try {
            JsonWriter(
                BufferedWriter(
                    OutputStreamWriter(FileOutputStream(tempFile), StandardCharsets.UTF_8)
                )
            ).use { writer ->
                writer.beginObject()
                writer.name("timestamp").value(payload.timestampMillis)

                if (payload.versionInfo != null) {
                    writer.name("versionInfo")
                    writer.beginObject()
                    writer.name("streamsSignature").value(payload.versionInfo.streamsSignature)
                    writer.name("channelsSignature").value(payload.versionInfo.channelsSignature)
                    writer.name("commitSha").value(payload.versionInfo.commitSha)
                    writer.name("commitDateIso").value(payload.versionInfo.commitDateIso)
                    writer.name("commitMessage").value(payload.versionInfo.commitMessage)
                    writer.name("lastModifiedHeader").value(payload.versionInfo.lastModifiedHeader)
                    writer.endObject()
                }

                writer.name("countries")
                writer.beginArray()
                payload.countries.sorted().forEach { writer.value(it) }
                writer.endArray()

                writer.name("channels")
                writer.beginArray()
                payload.channels.forEach { channel ->
                    writer.beginObject()
                    writer.name("id").value(channel.id)
                    writer.name("name").value(channel.name)
                    writer.name("streamUrl").value(channel.streamUrl)
                    writer.name("logoUrl").value(channel.logoUrl)
                    writer.name("country").value(channel.country)
                    writer.name("categories")
                    writer.beginArray()
                    channel.categories.forEach { writer.value(it) }
                    writer.endArray()
                    writer.name("primaryCategory").value(channel.primaryCategory)
                    writer.name("httpReferrer").value(channel.httpReferrer)
                    writer.name("userAgent").value(channel.userAgent)
                    writer.name("channelNumber").value(channel.channelNumber)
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

    private fun isValidStreamUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val lower = url.lowercase(Locale.US)
        return lower.startsWith("https://") || lower.startsWith("http://")
    }

    private fun isValidHttpUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val lower = url.lowercase(Locale.US)
        return lower.startsWith("https://") || lower.startsWith("http://")
    }

    private fun scoreStream(url: String, quality: String?): Int {
        val lowerUrl = url.lowercase(Locale.US)
        val isHls = lowerUrl.contains(".m3u8")
        val qualityLower = quality?.lowercase(Locale.US).orEmpty()

        val parsedQualityHeight = Regex("(\\d{3,4})p")
            .find(qualityLower)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()

        val resolutionScore = when {
            parsedQualityHeight != null -> parsedQualityHeight * 10
            qualityLower.contains("4k") || qualityLower.contains("uhd") -> 21_600
            qualityLower.contains("fhd") -> 10_800
            qualityLower.contains("hd") -> 7_200
            lowerUrl.contains("2160") || lowerUrl.contains("4k") || lowerUrl.contains("uhd") -> 21_600
            lowerUrl.contains("1080") || lowerUrl.contains("fhd") -> 10_800
            // Unlabeled HLS master playlists usually contain ABR variants up to 1080p
            isHls && (lowerUrl.contains("master") || lowerUrl.contains("playlist") || lowerUrl.contains("index")) -> 9_500
            lowerUrl.contains("720") -> 7_200
            lowerUrl.contains("576") -> 5_760
            lowerUrl.contains("480") -> 4_800
            lowerUrl.contains("360") -> 3_600
            isHls -> 8_500
            else -> 5_000
        }

        var score = resolutionScore
        if (isHls) score += 200
        if (lowerUrl.startsWith("https://")) score += 50
        return score
    }

    private fun scoreLogo(url: String, format: String?, width: Int): Int {
        val lowerUrl = url.lowercase(Locale.US)
        val isSvg = format == "SVG" || lowerUrl.endsWith(".svg")
        var score = if (isSvg) -100 else 50
        if (format == "PNG" || lowerUrl.endsWith(".png")) score += 20
        if (format == "WEBP" || lowerUrl.endsWith(".webp")) score += 15
        if (lowerUrl.startsWith("https://")) score += 10
        if (width in 128..1024) score += 15
        return score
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

    private data class HeadMetadata(
        val signature: String?,
        val lastModified: String?,
    )

    private data class StreamedResponse<T>(
        val data: T,
        val headMetadata: HeadMetadata,
    )

    private data class GithubCommitMeta(
        val sha: String,
        val dateIso: String?,
        val message: String?,
    )

    private data class NetworkFetchResult(
        val channels: List<Channel>,
        val versionInfo: RepoVersionInfo,
    )

    private data class RawChannelMeta(
        val id: String,
        val name: String,
        val country: String,
        val categories: List<String>,
    )

    private data class RawStream(
        val url: String,
        val httpReferrer: String?,
        val userAgent: String?,
        val score: Int,
    )

    private data class ScoredLogo(
        val url: String,
        val score: Int,
    )

    private data class CachePayload(
        val timestampMillis: Long,
        val countries: Set<String>,
        val channels: List<Channel>,
        val versionInfo: RepoVersionInfo?,
    )

    companion object {
        const val GITHUB_REPO_SLUG = "iptv-org/api"
        private const val URL_CHANNELS = "https://iptv-org.github.io/api/channels.json"
        private const val URL_STREAMS = "https://iptv-org.github.io/api/streams.json"
        private const val URL_LOGOS = "https://iptv-org.github.io/api/logos.json"
        private const val URL_GITHUB_LATEST_COMMIT =
            "https://api.github.com/repos/iptv-org/api/commits?per_page=1"
        private const val USER_AGENT_HEADER = "TV-IPTV-Android/1.0"
        private const val CACHE_FILE_NAME = "iptv_channels_cache.json"
        private const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L

        fun defaultHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }
    }
}
