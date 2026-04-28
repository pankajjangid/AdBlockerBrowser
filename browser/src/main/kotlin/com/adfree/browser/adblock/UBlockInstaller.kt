package com.adfree.browser.adblock

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

class UBlockInstaller(
    private val client: OkHttpClient,
    private val cacheFile: File,
    private val downloadUrl: String = DEFAULT_URL,
) {
    suspend fun ensureCached(maxAgeMillis: Long): Boolean = withContext(Dispatchers.IO) {
        if (cacheFile.exists() && System.currentTimeMillis() - cacheFile.lastModified() <= maxAgeMillis) {
            return@withContext true
        }
        runCatching {
            client.newCall(Request.Builder().url(downloadUrl).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val body = resp.body ?: return@use false
                cacheFile.parentFile?.mkdirs()
                val tmp = File(cacheFile.parentFile, cacheFile.name + ".part")
                tmp.outputStream().use { out -> body.byteStream().copyTo(out) }
                tmp.renameTo(cacheFile)
                true
            }
        }.getOrDefault(false)
    }

    fun cacheUri(): String = "file://${cacheFile.absolutePath}"

    companion object {
        const val DEFAULT_URL =
            "https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi"
        const val EXT_ID = "uBlock0@raymondhill.net"
    }
}
