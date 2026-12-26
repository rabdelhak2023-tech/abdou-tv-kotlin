package com.abdoutv.player

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AccountStatus(
    val status: String,
    val expiryFormatted: String,
    val expiryMillis: Long,
    val activeCons: String,
    val maxCons: String
)

object XtreamApi {
    private fun cleanBase(url: String): String = url.trim().trimEnd('/')

    fun buildStreamUrl(serverUrl: String, user: String, pass: String, streamId: String, ext: String): String {
        val base = cleanBase(serverUrl)
        return if (ext == "ts") {
            "$base/live/$user/$pass/$streamId.ts"
        } else {
            "$base/live/$user/$pass/$streamId.m3u8"
        }
    }

    private suspend fun fetchJson(urlStr: String): String = withContext(Dispatchers.IO) {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 25000
            setRequestProperty("User-Agent", "TiviMate/4.7.0 (Linux; Android 11)")
            setRequestProperty("Accept", "*/*")
            setRequestProperty("Connection", "close")
        }
        try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else ""
        } catch (_: Exception) {
            ""
        } finally {
            conn.disconnect()
        }
    }

    fun saveServerCache(context: Context, serverUrl: String, username: String, catsJson: String, streamsJson: String) {
        try {
            val key = "${serverUrl}_${username}".hashCode().toString()
            File(context.cacheDir, "cats_$key.json").writeText(catsJson)
            File(context.cacheDir, "streams_$key.json").writeText(streamsJson)
        } catch (_: Exception) {}
    }

    fun loadServerCache(context: Context, serverUrl: String, username: String): Pair<String, String>? {
        return try {
            val key = "${serverUrl}_${username}".hashCode().toString()
            val fCats = File(context.cacheDir, "cats_$key.json")
            val fStreams = File(context.cacheDir, "streams_$key.json")
            if (fCats.exists() && fStreams.exists() && fStreams.length() > 10) {
                Pair(fCats.readText(), fStreams.readText())
            } else null
        } catch (_: Exception) { null }
    }

    suspend fun getAccountStatus(serverUrl: String, user: String, pass: String): AccountStatus? =
        withContext(Dispatchers.IO) {
            try {
                val base = cleanBase(serverUrl)
                val body = fetchJson("$base/player_api.php?username=$user&password=$pass")
                if (body.isEmpty()) return@withContext null
                val uInfo = JSONObject(body).optJSONObject("user_info") ?: return@withContext null
                val rawStatus = uInfo.optString("status", "")
                val statusText = if (rawStatus.equals("Active", true)) AppLang.t("active") else rawStatus
                val expTs = uInfo.optString("exp_date", "").toLongOrNull() ?: 0L
                val expMillis = if (expTs > 0L) expTs * 1000L else 0L
                val expiryText = if (expMillis > 0L) {
                    val dt = Date(expMillis)
                    val datePart = SimpleDateFormat("yyyy/MM/dd - hh:mm", Locale.US).format(dt)
                    val hour24 = SimpleDateFormat("HH", Locale.US).format(dt).toIntOrNull() ?: 0
                    "$datePart ${AppLang.period(hour24)}"
                } else {
                    AppLang.t("unlimited")
                }
                AccountStatus(
                    status = statusText,
                    expiryFormatted = expiryText,
                    expiryMillis = expMillis,
                    activeCons = uInfo.optString("active_cons", "0"),
                    maxCons = uInfo.optString("max_connections", "1")
                )
            } catch (_: Exception) {
                null
            }
        }

    suspend fun getCategories(prefs: PrefsManager, forceRefresh: Boolean = false, context: Context? = null): List<CategoryItem> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                if (context != null) {
                    val fileCached = loadServerCache(context, prefs.serverUrl, prefs.username)?.first
                    if (!fileCached.isNullOrEmpty()) {
                        return@withContext parseCategories(fileCached)
                    }
                }
                val cached = prefs.getCachedCategories()
                if (cached.isNotEmpty()) return@withContext cached
            }
            val base = cleanBase(prefs.serverUrl)
            val body = fetchJson("$base/player_api.php?username=${prefs.username}&password=${prefs.password}&action=get_live_categories")
            if (body.isEmpty()) return@withContext prefs.getCachedCategories()

            val result = parseCategories(body)
            prefs.saveCachedCategories(result)
            if (context != null) {
                val existingStreams = loadServerCache(context, prefs.serverUrl, prefs.username)?.second ?: ""
                saveServerCache(context, prefs.serverUrl, prefs.username, body, existingStreams)
            }
            result
        }

    suspend fun getChannels(prefs: PrefsManager, forceRefresh: Boolean = false, context: Context? = null): List<ChannelItem> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                if (context != null) {
                    val fileCached = loadServerCache(context, prefs.serverUrl, prefs.username)?.second
                    if (!fileCached.isNullOrEmpty()) {
                        return@withContext parseChannels(fileCached)
                    }
                }
                val cached = prefs.getCachedChannels()
                if (cached.isNotEmpty()) return@withContext cached
            }
            val base = cleanBase(prefs.serverUrl)
            val body = fetchJson("$base/player_api.php?username=${prefs.username}&password=${prefs.password}&action=get_live_streams")
            if (body.isEmpty()) return@withContext prefs.getCachedChannels()

            val result = parseChannels(body)
            prefs.saveCachedChannels(result)
            if (context != null) {
                val existingCats = loadServerCache(context, prefs.serverUrl, prefs.username)?.first ?: ""
                saveServerCache(context, prefs.serverUrl, prefs.username, existingCats, body)
            }
            result
        }

    private fun parseCategories(jsonStr: String): List<CategoryItem> {
        val arr = JSONArray(jsonStr)
        val result = mutableListOf<CategoryItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            result.add(CategoryItem(o.optString("category_id"), o.optString("category_name")))
        }
        return result
    }

    private fun parseChannels(jsonStr: String): List<ChannelItem> {
        val arr = JSONArray(jsonStr)
        val result = mutableListOf<ChannelItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            result.add(
                ChannelItem(
                    id = o.optString("stream_id"),
                    name = o.optString("name"),
                    categoryId = o.optString("category_id"),
                    logo = o.optString("stream_icon")
                )
            )
        }
        return result
    }
}
