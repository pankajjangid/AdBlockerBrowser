package com.adfree.browser.adblock

object EasyListFilter {
    @Volatile private var current: EasyListFallback? = null

    fun install(parsed: EasyListFallback) { current = parsed }

    fun shouldBlock(url: String): Boolean = current?.shouldBlock(url) ?: false
}
