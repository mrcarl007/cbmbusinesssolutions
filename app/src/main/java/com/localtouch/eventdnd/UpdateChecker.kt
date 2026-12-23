package com.localtouch.eventdnd

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Update(val version: String, val downloadUrl: String)

/** Asks GitHub for the newest published version. Sends nothing about the user or their calendar. */
object UpdateChecker {
    // The repository's permanent ID, so this keeps working if the repository is renamed.
    private const val LATEST = "https://api.github.com/repositories/1049494920/releases/latest"

    /** Uses the network, so call it off the main thread. Null if up to date or unreachable. */
    fun check(installed: String, url: String = LATEST): Update? = runCatching {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            parse(connection.inputStream.bufferedReader().use { it.readText() }, installed)
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    internal fun parse(json: String, installed: String): Update? {
        val release = JSONObject(json)
        val version = release.getString("tag_name").removePrefix("v")
        if (!isNewer(version, installed)) return null
        val assets = release.getJSONArray("assets")
        return (0 until assets.length())
            .map { assets.getJSONObject(it).getString("browser_download_url") }
            .firstOrNull { it.startsWith("https://github.com/") && it.endsWith(".apk") }
            ?.let { Update(version, it) }
    }

    internal fun isNewer(candidate: String, installed: String): Boolean {
        val a = candidate.split(".").map { it.toInt() }
        val b = installed.split(".").map { it.toInt() }
        for (i in 0 until maxOf(a.size, b.size)) {
            val difference = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
            if (difference != 0) return difference > 0
        }
        return false
    }
}
