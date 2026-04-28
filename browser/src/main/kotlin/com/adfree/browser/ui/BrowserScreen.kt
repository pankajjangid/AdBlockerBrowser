package com.adfree.browser.ui

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adfree.browser.BrowserConfig
import com.adfree.browser.engine.BrowserViewModel
import kotlinx.coroutines.flow.MutableSharedFlow

@Composable
fun BrowserScreen(
    initialUrl: String,
    config: BrowserConfig,
    onCloseRequest: () -> Unit,
    viewModel: BrowserViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var currentUrl by remember { mutableStateOf(initialUrl) }
    val context = LocalContext.current

    val reloadSignal = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    val backSignal = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    val forwardSignal = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (config.showUrlBar) {
                UrlBar(
                    url = state.url.ifEmpty { currentUrl },
                    editable = config.allowUrlEdit,
                    onSubmit = { typed -> currentUrl = typed },
                )
            }
            ProgressBar(progress = state.progress, visible = state.loading)
            AndroidEngineView(
                url = currentUrl,
                enableAdBlock = config.enableAdBlock,
                enableJavaScript = config.enableJavaScript,
                userAgent = config.userAgent,
                viewModel = viewModel,
                reloadSignal = reloadSignal,
                backSignal = backSignal,
                forwardSignal = forwardSignal,
                modifier = Modifier.weight(1f),
            )
            Toolbar(
                canGoBack = state.canGoBack,
                canGoForward = state.canGoForward,
                showNav = config.showNavButtons,
                showRefresh = config.showRefreshButton,
                showShare = config.showShareButton,
                onBack = { if (state.canGoBack) backSignal.tryEmit(Unit) else onCloseRequest() },
                onForward = { forwardSignal.tryEmit(Unit) },
                onRefresh = { reloadSignal.tryEmit(Unit) },
                onShare = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, state.url.ifEmpty { currentUrl })
                    }
                    context.startActivity(Intent.createChooser(send, null))
                },
            )
        }
    }
}
