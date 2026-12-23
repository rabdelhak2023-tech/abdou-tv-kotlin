package com.abdoutv.player

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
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

    private fun fetchString(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 12000
            setRequestProperty("User-Agent", "TiviMate/4.7.0 (Linux; Android)")
        }
        return conn.inputStream.bufferedReader().use { it.readText() }
    }

    suspend fun getAccountStatus(serverUrl: String, user: String, pass: String): AccountStatus? =
        withContext(Dispatchers.IO) {
            try {
                val base = cleanBase(serverUrl)
                val body = fetchString("$base/player_api.php?username=$user&password=$pass")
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

    suspend fun getCategories(prefs: PrefsManager, forceRefresh: Boolean = false): List<CategoryItem> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                val cached = prefs.getCachedCategories()
                if (cached.isNotEmpty()) return@withContext cached
            }
            val base = cleanBase(prefs.serverUrl)
            val body = fetchString("$base/player_api.php?username=${prefs.username}&password=${prefs.password}&action=get_live_categories")
            val arr = JSONArray(body)
            val result = mutableListOf<CategoryItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                result.add(CategoryItem(o.optString("category_id"), o.optString("category_name")))
            }
            prefs.saveCachedCategories(result)
            result
        }

    suspend fun getChannels(prefs: PrefsManager, forceRefresh: Boolean = false): List<ChannelItem> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                val cached = prefs.getCachedChannels()
                if (cached.isNotEmpty()) return@withContext cached
            }
            val base = cleanBase(prefs.serverUrl)
            val body = fetchString("$base/player_api.php?username=${prefs.username}&password=${prefs.password}&action=get_live_streams")
            val arr = JSONArray(body)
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
            prefs.saveCachedChannels(result)
            result
        }
}
