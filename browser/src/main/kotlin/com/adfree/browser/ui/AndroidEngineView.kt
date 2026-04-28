package com.adfree.browser.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.adfree.browser.adblock.EasyListFilter
import com.adfree.browser.engine.BrowserViewModel
import com.adfree.browser.engine.EngineHolder
import kotlinx.coroutines.flow.SharedFlow
import mozilla.components.browser.engine.gecko.GeckoEngineView
import mozilla.components.concept.engine.EngineSession
import mozilla.components.concept.engine.request.RequestInterceptor

@Composable
fun AndroidEngineView(
    url: String,
    enableAdBlock: Boolean,
    enableJavaScript: Boolean,
    userAgent: String?,
    viewModel: BrowserViewModel,
    reloadSignal: SharedFlow<Unit>,
    backSignal: SharedFlow<Unit>,
    forwardSignal: SharedFlow<Unit>,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val session = remember {
        val engine = EngineHolder.get(ctx)
        engine.createSession().apply {
            // Note: javascriptEnabled is engine-level in Mozac/GeckoView, not per-session.
            // It's set globally in EngineHolder. The BrowserConfig.enableJavaScript flag
            // is currently advisory; per-session JS toggle is not supported by GeckoEngineSession.
            userAgent?.let { settings.userAgentString = it }
            if (enableAdBlock) {
                settings.requestInterceptor = object : RequestInterceptor {
                    override fun onLoadRequest(
                        engineSession: EngineSession,
                        uri: String,
                        lastUri: String?,
                        hasUserGesture: Boolean,
                        isSameDomain: Boolean,
                        isRedirect: Boolean,
                        isDirectNavigation: Boolean,
                        isSubframeRequest: Boolean,
                    ): RequestInterceptor.InterceptionResponse? =
                        if (EasyListFilter.shouldBlock(uri))
                            RequestInterceptor.InterceptionResponse.Content("", "text/plain", "UTF-8")
                        else null
                }
            }
            register(object : EngineSession.Observer {
                override fun onLoadingStateChange(loading: Boolean) {
                    if (loading) viewModel.onLoadingStart(url) else viewModel.onLoadingFinished()
                }
                override fun onProgress(progress: Int) = viewModel.onProgress(progress)
                override fun onTitleChange(title: String) = viewModel.onTitleChanged(title)
                override fun onNavigationStateChange(canGoBack: Boolean?, canGoForward: Boolean?) {
                    viewModel.onNavigationChanged(canGoBack == true, canGoForward == true)
                }
            })
            loadUrl(url)
        }
    }

    LaunchedEffect(reloadSignal) { reloadSignal.collect { session.reload() } }
    LaunchedEffect(backSignal)   { backSignal.collect   { session.goBack() } }
    LaunchedEffect(forwardSignal){ forwardSignal.collect{ session.goForward() } }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { c -> GeckoEngineView(c).apply { render(session) } },
    )
}
