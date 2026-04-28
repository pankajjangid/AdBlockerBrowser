package com.adfree.browser

import android.content.Context
import android.content.Intent
import android.net.Uri

object AdFreeBrowser {

    fun open(context: Context, url: String, config: BrowserConfig = BrowserConfig()) {
        val parsed = Uri.parse(url)
        require(parsed.scheme == "http" || parsed.scheme == "https") {
            "AdFreeBrowser supports http/https only, got: $url"
        }
        val intent = Intent(context, BrowserActivity::class.java).apply {
            putExtra(BrowserActivity.EXTRA_URL, url)
            putExtra(BrowserActivity.EXTRA_CONFIG, config)
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
