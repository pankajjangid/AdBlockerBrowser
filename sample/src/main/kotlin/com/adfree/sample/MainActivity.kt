package com.adfree.sample

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
                    SampleHarness()
                }
            }
        }
    }
}

@Composable
private fun SampleHarness() {
    val ctx = LocalContext.current
    var customUrl by rememberSaveable { mutableStateOf("https://www.example.com") }
    var showUrlBar by rememberSaveable { mutableStateOf(true) }
    var allowEdit by rememberSaveable { mutableStateOf(false) }
    var enableAdBlock by rememberSaveable { mutableStateOf(true) }
    var dark by rememberSaveable { mutableStateOf(false) }

    fun launch(url: String, config: BrowserConfig) {
        runCatching { AdFreeBrowser.open(ctx, url, config) }
            .onFailure { Toast.makeText(ctx, "Bad URL: ${it.message}", Toast.LENGTH_SHORT).show() }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("AdFreeBrowser Sample", style = MaterialTheme.typography.titleLarge)

        OutlinedTextField(
            value = customUrl,
            onValueChange = { customUrl = it },
            label = { Text("URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = {
                launch(customUrl, BrowserConfig(
                    showUrlBar = showUrlBar,
                    allowUrlEdit = allowEdit,
                    enableAdBlock = enableAdBlock,
                    theme = if (dark) BrowserTheme.Dark else BrowserTheme.System,
                ))
            }),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToggleChip("URL bar", showUrlBar) { showUrlBar = it }
            ToggleChip("Edit URL", allowEdit) { allowEdit = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToggleChip("Ad block", enableAdBlock) { enableAdBlock = it }
            ToggleChip("Dark", dark) { dark = it }
        }

        Button(
            onClick = {
                launch(customUrl, BrowserConfig(
                    showUrlBar = showUrlBar,
                    allowUrlEdit = allowEdit,
                    enableAdBlock = enableAdBlock,
                    theme = if (dark) BrowserTheme.Dark else BrowserTheme.System,
                ))
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Open custom URL") }

        HorizontalDivider()
        Text("Quick presets", style = MaterialTheme.typography.titleMedium)

        Button(
            onClick = { launch("https://www.speedtest.net", BrowserConfig()) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("speedtest.net (defaults)") }

        Button(
            onClick = {
                launch("https://www.cnet.com",
                    BrowserConfig(showUrlBar = false, theme = BrowserTheme.Dark))
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("cnet.com (no URL bar, dark)") }

        Button(
            onClick = { launch("https://example.org", BrowserConfig(enableAdBlock = false)) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("example.org (ad-block OFF)") }

        Button(
            onClick = {
                launch("https://duckduckgo.com",
                    BrowserConfig(allowUrlEdit = true, showShareButton = true))
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("duckduckgo (editable + share)") }
    }
}

@Composable
private fun ToggleChip(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    androidx.compose.material3.FilterChip(
        selected = checked,
        onClick = { onChange(!checked) },
        label = { Text(label) },
    )
}
