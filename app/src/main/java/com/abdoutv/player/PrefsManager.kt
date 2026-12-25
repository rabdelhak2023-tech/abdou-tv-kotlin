package com.abdoutv.player

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ServerItem(
    val name: String,
    val url: String,
    val user: String,
    val pass: String
)

data class CategoryItem(
    val id: String,
    val name: String
)

data class ChannelItem(
    val id: String,
    val name: String,
    val categoryId: String,
    val logo: String,
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val serverName: String = ""
)

class PrefsManager(context: Context) {
    private val prefs = context.getSharedPreferences("abdou_tv_prefs", Context.MODE_PRIVATE)

    var serverUrl: String
        get() = prefs.getString("server_url", "") ?: ""
        set(v) = prefs.edit().putString("server_url", v).apply()

    var username: String
        get() = prefs.getString("username", "") ?: ""
        set(v) = prefs.edit().putString("username", v).apply()

    var password: String
        get() = prefs.getString("password", "") ?: ""
        set(v) = prefs.edit().putString("password", v).apply()

    var appLang: String
        get() = prefs.getString("app_lang", "ar") ?: "ar"
        set(v) {
            AppLang.current = v
            prefs.edit().putString("app_lang", v).apply()
        }

    var appTheme: String
        get() = prefs.getString("app_theme", "dark") ?: "dark"
        set(v) = prefs.edit().putString("app_theme", v).apply()

    var cornerStyle: String
        get() = prefs.getString("corner_style", "rounded") ?: "rounded"
        set(v) = prefs.edit().putString("corner_style", v).apply()

    var clockPosition: String
        get() = prefs.getString("clock_position", "off") ?: "off"
        set(v) = prefs.edit().putString("clock_position", v).apply()

    var clockAlpha: Float
        get() = prefs.getFloat("clock_alpha", 0.85f)
        set(v) = prefs.edit().putFloat("clock_alpha", v).apply()

    // حجم خط الساعة: 18, 24, 32, 40
    var clockSize: Int
        get() = prefs.getInt("clock_size", 24)
        set(v) = prefs.edit().putInt("clock_size", v).apply()
        
     // اتجاه الشاشة: auto, landscape, portrait
    var screenOrientation: String
        get() = prefs.getString("screen_orientation", "auto") ?: "auto"
        set(v) = prefs.edit().putString("screen_orientation", v).apply()
       
    var streamFormat: String
        get() = prefs.getString("stream_format", "auto") ?: "auto"
        set(v) = prefs.edit().putString("stream_format", v).apply()

    var aspectMode: String
        get() = prefs.getString("aspect_mode", "fill") ?: "fill"
        set(v) = prefs.edit().putString("aspect_mode", v).apply()

    var bannerDuration: Int
        get() = prefs.getInt("banner_duration", 4)
        set(v) = prefs.edit().putInt("banner_duration", v).apply()

    var userAgent: String
        get() = prefs.getString("user_agent", "TiviMate/4.7.0 (Linux; Android)") ?: "TiviMate/4.7.0 (Linux; Android)"
        set(v) = prefs.edit().putString("user_agent", v).apply()

    var lastStreamId: String
        get() = prefs.getString("last_stream_id", "") ?: ""
        set(v) = prefs.edit().putString("last_stream_id", v).apply()

    var cachedExpiry: String
        get() = prefs.getString("cached_expiry", "") ?: ""
        set(v) = prefs.edit().putString("cached_expiry", v).apply()

    var cachedExpiryMillis: Long
        get() = prefs.getLong("cached_expiry_millis", 0L)
        set(v) = prefs.edit().putLong("cached_expiry_millis", v).apply()

    fun getServers(): MutableList<ServerItem> {
        val raw = prefs.getString("saved_servers", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<ServerItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(ServerItem(o.optString("name"), o.optString("url"), o.optString("user"), o.optString("pass")))
        }
        return list
    }

    fun saveServers(list: List<ServerItem>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("name", it.name)
                put("url", it.url)
                put("user", it.user)
                put("pass", it.pass)
            })
        }
        prefs.edit().putString("saved_servers", arr.toString()).apply()
    }

    fun getGlobalFavorites(): MutableList<ChannelItem> {
        val raw = prefs.getString("global_favorites_json", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<ChannelItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                ChannelItem(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    categoryId = "FAV",
                    logo = o.optString("logo"),
                    serverUrl = o.optString("serverUrl"),
                    username = o.optString("username"),
                    password = o.optString("password"),
                    serverName = o.optString("serverName")
                )
            )
        }
        return list
    }

    private fun saveGlobalFavorites(list: List<ChannelItem>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("logo", it.logo)
                put("serverUrl", it.serverUrl)
                put("username", it.username)
                put("password", it.password)
                put("serverName", it.serverName)
            })
        }
        prefs.edit().putString("global_favorites_json", arr.toString()).apply()
    }

    fun moveGlobalFavorite(fromIndex: Int, toIndex: Int): List<ChannelItem> {
        val list = getGlobalFavorites()
        if (fromIndex in list.indices && toIndex in list.indices && fromIndex != toIndex) {
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            saveGlobalFavorites(list)
        }
        return list
    }

    fun toggleGlobalFavorite(ch: ChannelItem): List<ChannelItem> {
        val list = getGlobalFavorites()
        val sUrl = ch.serverUrl.ifEmpty { serverUrl }
        val sUser = ch.username.ifEmpty { username }
        val sPass = ch.password.ifEmpty { password }
        val sName = ch.serverName.ifEmpty {
            getServers().find { it.url == sUrl && it.user == sUser }?.name ?: sUser
        }

        val existingIdx = list.indexOfFirst {
            it.id == ch.id && it.serverUrl == sUrl && it.username == sUser
        }
        if (existingIdx != -1) {
            list.removeAt(existingIdx)
        } else {
            list.add(
                ChannelItem(
                    id = ch.id,
                    name = ch.name,
                    categoryId = "FAV",
                    logo = ch.logo,
                    serverUrl = sUrl,
                    username = sUser,
                    password = sPass,
                    serverName = sName
                )
            )
        }
        saveGlobalFavorites(list)
        return list
    }

    fun getHiddenCategories(): MutableSet<String> =
        (prefs.getStringSet("hidden_cat_ids", emptySet()) ?: emptySet()).toMutableSet()

    fun saveHiddenCategories(set: Set<String>) =
        prefs.edit().putStringSet("hidden_cat_ids", set).apply()

    fun getHiddenChannels(): MutableSet<String> =
        (prefs.getStringSet("hidden_chan_ids", emptySet()) ?: emptySet()).toMutableSet()

    fun saveHiddenChannels(set: Set<String>) =
        prefs.edit().putStringSet("hidden_chan_ids", set).apply()

    fun getCachedCategories(): MutableList<CategoryItem> {
        val raw = prefs.getString("cached_categories", "") ?: ""
        if (raw.isEmpty()) return mutableListOf()
        val arr = JSONArray(raw)
        return MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            CategoryItem(o.optString("id"), o.optString("name"))
        }
    }

    fun saveCachedCategories(list: List<CategoryItem>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("id", it.id).put("name", it.name)) }
        prefs.edit().putString("cached_categories", arr.toString()).apply()
    }

    fun getCachedChannels(): MutableList<ChannelItem> {
        val raw = prefs.getString("cached_channels", "") ?: ""
        if (raw.isEmpty()) return mutableListOf()
        val arr = JSONArray(raw)
        return MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ChannelItem(o.optString("id"), o.optString("name"), o.optString("categoryId"), o.optString("logo"))
        }
    }

    fun saveCachedChannels(list: List<ChannelItem>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("categoryId", it.categoryId)
                put("logo", it.logo)
            })
        }
        prefs.edit().putString("cached_channels", arr.toString()).apply()
    }

    fun clearStreamCache() {
        prefs.edit()
            .remove("cached_categories")
            .remove("cached_channels")
            .remove("cached_expiry")
            .remove("cached_expiry_millis")
            .remove("hidden_cat_ids")
            .remove("hidden_chan_ids")
            .apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}
