package com.adfree.browser.engine

import android.content.Context
import mozilla.components.browser.engine.gecko.GeckoEngine
import mozilla.components.concept.engine.DefaultSettings
import mozilla.components.concept.engine.Engine
import mozilla.components.concept.engine.EngineSession
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

object EngineHolder {

    @Volatile private var engineInternal: Engine? = null
    @Volatile private var runtimeInternal: GeckoRuntime? = null

    fun get(context: Context): Engine {
        engineInternal?.let { return it }
        return synchronized(this) {
            engineInternal ?: createEngine(context.applicationContext).also { engineInternal = it }
        }
    }

    fun runtime(): GeckoRuntime =
        runtimeInternal ?: error("EngineHolder.get(context) must be called before runtime().")

    private fun createEngine(appContext: Context): Engine {
        val runtimeSettings = GeckoRuntimeSettings.Builder()
            .aboutConfigEnabled(false)
            .javaScriptEnabled(true)
            .build()
        val runtime = GeckoRuntime.create(appContext, runtimeSettings)
        runtimeInternal = runtime
        val defaultSettings = DefaultSettings(
            javascriptEnabled = true,
            trackingProtectionPolicy = EngineSession.TrackingProtectionPolicy.recommended(),
        )
        return GeckoEngine(appContext, defaultSettings, runtime)
    }
}
