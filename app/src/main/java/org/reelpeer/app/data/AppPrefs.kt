package org.reelpeer.app.data

import android.content.Context

class AppPrefs(context: Context) {
    private val sp = context.getSharedPreferences("reelpeer_client", Context.MODE_PRIVATE)

    var serverUrl: String
        get() = sp.getString(KEY_SERVER, "")?.trim().orEmpty()
        set(value) {
            val clean = normalizeUrl(value)
            sp.edit().putString(KEY_SERVER, clean).apply()
            if (clean.isNotEmpty()) {
                val updated = (listOf(clean) + recentServers.filterNot { it.equals(clean, ignoreCase = true) }).take(5)
                sp.edit().putString(KEY_RECENT_SERVERS, updated.joinToString("\n")).apply()
            }
        }

    val recentServers: List<String>
        get() = sp.getString(KEY_RECENT_SERVERS, "")
            .orEmpty()
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    fun getCookie(hostKey: String): String =
        sp.getString(KEY_COOKIE_PREFIX + hostKey, "").orEmpty()

    fun setCookie(hostKey: String, value: String) {
        if (value.isEmpty()) {
            sp.edit().remove(KEY_COOKIE_PREFIX + hostKey).apply()
        } else {
            sp.edit().putString(KEY_COOKIE_PREFIX + hostKey, value).apply()
        }
    }

    fun clearAllCookies() {
        val ed = sp.edit()
        sp.all.keys.filter { it.startsWith(KEY_COOKIE_PREFIX) }.forEach { ed.remove(it) }
        ed.apply()
    }

    companion object {
        private const val KEY_SERVER = "server_url"
        private const val KEY_RECENT_SERVERS = "recent_servers"
        private const val KEY_COOKIE_PREFIX = "cookie_"

        fun normalizeUrl(raw: String): String {
            var s = raw.trim().trimEnd('/')
            if (s.isEmpty()) return ""
            if (!s.startsWith("http://", ignoreCase = true) && !s.startsWith("https://", ignoreCase = true)) {
                s = "http://$s"
            }
            return s
        }
    }
}
