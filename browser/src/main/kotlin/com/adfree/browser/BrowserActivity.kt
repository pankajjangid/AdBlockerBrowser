package com.adfree.browser

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.adfree.browser.adblock.AdBlockManager
import com.adfree.browser.ui.BrowserScreen

class BrowserActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL).orEmpty()
        val config = readConfig(intent) ?: BrowserConfig()

        if (config.enableAdBlock) {
            AdBlockManager(applicationContext).bootstrap()
        }

        setContent {
            BrowserScreen(
                initialUrl = url,
                config = config,
                onCloseRequest = { finish() },
            )
        }
    }

    private fun readConfig(intent: Intent): BrowserConfig? =
        if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(EXTRA_CONFIG, BrowserConfig::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_CONFIG)
        }

    companion object {
        const val EXTRA_URL = "com.adfree.browser.EXTRA_URL"
        const val EXTRA_CONFIG = "com.adfree.browser.EXTRA_CONFIG"
    }
}
