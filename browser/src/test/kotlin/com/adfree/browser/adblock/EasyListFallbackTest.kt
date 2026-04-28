package com.adfree.browser.adblock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EasyListFallbackTest {

    private val sample = """
        ! Title: EasyList tiny sample
        ! Version: test
        ||ads.example.com^
        ||tracker.test^${'$'}third-party
        ##.banner-ad
        @@||good.example.com^

        ||analytics.foo.bar^
    """.trimIndent()

    @Test
    fun `parses block rules, ignores comments, blanks, and cosmetic rules`() {
        val parser = EasyListFallback.parse(sample)

        assertEquals(3, parser.blockRules.size)
        assertTrue(parser.blockRules.any { it.host == "ads.example.com" })
        assertTrue(parser.blockRules.any { it.host == "tracker.test" })
        assertTrue(parser.blockRules.any { it.host == "analytics.foo.bar" })
    }

    @Test
    fun `respects allow-rule exceptions`() {
        val parser = EasyListFallback.parse(sample)

        assertTrue(parser.shouldBlock("https://ads.example.com/banner.png"))
        assertTrue(parser.shouldBlock("https://sub.ads.example.com/x.js"))
        assertFalse(parser.shouldBlock("https://good.example.com/x"))
        assertFalse(parser.shouldBlock("https://example.com/x"))
    }

    @Test
    fun `empty input yields zero rules and blocks nothing`() {
        val parser = EasyListFallback.parse("")
        assertEquals(0, parser.blockRules.size)
        assertFalse(parser.shouldBlock("https://anything.test"))
    }
}
