package com.adfree.browser.adblock

import android.content.Context
import com.adfree.browser.engine.EngineHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import mozilla.components.concept.engine.webextension.InstallationMethod
import mozilla.components.concept.engine.webextension.WebExtension
import okhttp3.OkHttpClient
import java.io.File

class AdBlockManager(
    private val appContext: Context,
    private val client: OkHttpClient = OkHttpClient(),
    private val refreshIntervalMillis: Long = 7L * 24 * 60 * 60 * 1000,
) {
    @Volatile private var bootstrapped = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val installer by lazy {
        UBlockInstaller(
            client = client,
            cacheFile = File(appContext.filesDir, "extensions/ublock.xpi"),
        )
    }

    fun bootstrap(onResult: (Outcome) -> Unit = {}) {
        if (bootstrapped) { onResult(Outcome.AlreadyActive); return }
        bootstrapped = true
        scope.launch { runCatching { doBootstrap(onResult) }.onFailure { onResult(Outcome.Failed(it)) } }
    }

    private suspend fun doBootstrap(onResult: (Outcome) -> Unit) {
        val engine = EngineHolder.get(appContext)
        val ok = installer.ensureCached(refreshIntervalMillis)
        if (!ok) { activateFallback(); onResult(Outcome.UsingFallback("download failed")); return }
        engine.installWebExtension(
            url = installer.cacheUri(),
            installationMethod = InstallationMethod.FROM_FILE,
            onSuccess = { _: WebExtension -> onResult(Outcome.UBlockActive) },
            onError = { throwable ->
                activateFallback()
                onResult(Outcome.UsingFallback("install failed: ${throwable.message}"))
            },
        )
    }

    private fun activateFallback() {
        val text = runCatching {
            File(appContext.filesDir, "filters/easylist.txt")
                .takeIf { it.exists() }?.readText()
                ?: appContext.assets.open("easylist.txt").bufferedReader().use { it.readText() }
        }.getOrDefault("")
        EasyListFilter.install(EasyListFallback.parse(text))
    }

    sealed interface Outcome {
        data object UBlockActive : Outcome
        data object AlreadyActive : Outcome
        data class UsingFallback(val reason: String) : Outcome
        data class Failed(val error: Throwable) : Outcome
    }
}
