package com.adfree.browser

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.adfree.browser.adblock.EasyListFallback
import com.adfree.browser.adblock.EasyListFilter
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdBlockEndToEndTest {
    @Test
    fun filterBlocksKnownTrackerHostFromBundledList() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val text = ctx.assets.open("easylist.txt").bufferedReader().use { it.readText() }
        EasyListFilter.install(EasyListFallback.parse(text))

        val blockedExamples = listOf(
            "https://doubleclick.net/ads/x.js",
            "https://googleadservices.com/pagead/conversion.js",
        )
        blockedExamples.forEach { url ->
            assertTrue("expected $url to be blocked", EasyListFilter.shouldBlock(url))
        }
    }
}
