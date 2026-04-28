package com.adfree.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.adfree.browser.AdFreeBrowser
import com.adfree.browser.BrowserConfig
import com.adfree.browser.BrowserTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val ctx = LocalContext.current
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("AdFreeBrowser sample harness", style = MaterialTheme.typography.titleLarge)
                        Button(onClick = {
                            AdFreeBrowser.open(ctx, "https://www.speedtest.net")
                        }) { Text("Open speedtest.net (default config)") }
                        Button(onClick = {
                            AdFreeBrowser.open(ctx, "https://www.cnet.com",
                                BrowserConfig(showUrlBar = false, theme = BrowserTheme.Dark))
                        }) { Text("Open cnet.com (no URL bar, dark)") }
                        Button(onClick = {
                            AdFreeBrowser.open(ctx, "https://example.org",
                                BrowserConfig(enableAdBlock = false))
                        }) { Text("Open example.org (ad-block OFF)") }
                        Button(onClick = {
                            AdFreeBrowser.open(ctx, "https://duckduckgo.com",
                                BrowserConfig(allowUrlEdit = true, showShareButton = true))
                        }) { Text("Open duckduckgo (editable URL + share)") }
                    }
                }
            }
        }
    }
}
