package com.adfree.browser.adblock

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class UBlockInstallerTest {

    @get:Rule val tmp = TemporaryFolder()

    private fun mockClient(body: ByteArray, code: Int = 200): OkHttpClient {
        val client = mockk<OkHttpClient>()
        val call = mockk<Call>()
        every { client.newCall(any()) } returns call
        every { call.execute() } returns Response.Builder()
            .request(Request.Builder().url("https://addons.mozilla.org/test.xpi").build())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body(body.toResponseBody())
            .build()
        return client
    }

    @Test
    fun `downloads xpi to cache file when not present`() = runTest {
        val cache = File(tmp.root, "ublock.xpi")
        val installer = UBlockInstaller(client = mockClient("PK\u0003\u0004hello".toByteArray()), cacheFile = cache)

        val ok = installer.ensureCached(maxAgeMillis = Long.MAX_VALUE)

        assertTrue(ok)
        assertTrue(cache.exists())
        assertTrue(cache.length() > 0)
    }

    @Test
    fun `skips download when cached file is fresh`() = runTest {
        val cache = File(tmp.root, "ublock.xpi").apply {
            writeBytes(ByteArray(64))
            setLastModified(System.currentTimeMillis())
        }
        val client = mockk<OkHttpClient>(relaxed = false)
        val installer = UBlockInstaller(client = client, cacheFile = cache)

        val ok = installer.ensureCached(maxAgeMillis = 7L * 24 * 60 * 60 * 1000)

        assertTrue(ok)
    }

    @Test
    fun `returns false when server replies non-200`() = runTest {
        val cache = File(tmp.root, "ublock.xpi")
        val installer = UBlockInstaller(client = mockClient(ByteArray(0), code = 503), cacheFile = cache)

        val ok = installer.ensureCached(maxAgeMillis = Long.MAX_VALUE)

        assertFalse(ok)
        assertFalse(cache.exists())
    }
}
