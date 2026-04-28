package com.adfree.browser.adblock

import android.net.Uri

class EasyListFallback private constructor(
    val blockRules: List<HostRule>,
    val allowRules: List<HostRule>,
) {
    data class HostRule(val host: String)

    fun shouldBlock(url: String): Boolean {
        val host = runCatching { Uri.parse(url).host }.getOrNull() ?: return false
        if (allowRules.any { host.matches(it.host) }) return false
        return blockRules.any { host.matches(it.host) }
    }

    private fun String.matches(pattern: String): Boolean =
        this == pattern || this.endsWith(".$pattern")

    companion object {
        private val BLOCK = Regex("""^\|\|([a-zA-Z0-9.\-]+)\^""")
        private val ALLOW = Regex("""^@@\|\|([a-zA-Z0-9.\-]+)\^""")

        fun parse(input: String): EasyListFallback {
            val block = mutableListOf<HostRule>()
            val allow = mutableListOf<HostRule>()
            input.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("!") && !it.startsWith("[") }
                .forEach { line ->
                    if (line.startsWith("##") || line.contains("##")) return@forEach
                    ALLOW.find(line)?.let { allow += HostRule(it.groupValues[1]); return@forEach }
                    BLOCK.find(line)?.let { block += HostRule(it.groupValues[1]) }
                }
            return EasyListFallback(block.toList(), allow.toList())
        }
    }
}
