package com.adfree.browser.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun ProgressBar(progress: Int, visible: Boolean, modifier: Modifier = Modifier) {
    if (!visible || progress >= 100) return
    LinearProgressIndicator(
        progress = { progress / 100f },
        modifier = modifier.fillMaxWidth(),
    )
}
