# AdFreeBrowser Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Ship a reusable Android library module (`:browser`, MPL-2.0) that wraps GeckoView via Mozilla Android Components, fetches uBlock Origin at runtime from addons.mozilla.org, and exposes a one-call `AdFreeBrowser.open(ctx, url, config)` API plus a `BrowserFragment` for inline embedding.

**Architecture:** Library module hosts a singleton `GeckoRuntime` (GeckoView mandates one per process). On first launch the library downloads the signed uBO XPI and installs it via `WebExtensionController`; if the download or signature check fails, an EasyList-backed `ContentBlockingController` feed activates as a fallback. `BrowserActivity` (Compose) and `BrowserFragment` both pull `EngineSession` from the singleton; `BrowserViewModel` drives URL bar / progress / nav state. A `:sample` app exercises every `BrowserConfig` permutation as a manual smoke harness.

**Tech Stack:** Kotlin 2.x, Compose BOM 2026.x, AGP 8.x, JDK 17, Mozilla Android Components (`browser-engine-gecko`, `concept-engine`, `feature-session`, `feature-webcompat`), GeckoView release channel, OkHttp 4.x for the XPI fetch, JUnit4 + Robolectric + AndroidX Test for unit tests, MockK for mocking, Espresso for instrumented tests.

**Reference docs the implementer should pull via Context7 BEFORE coding (notes in Task 0):**
- `mozilla-mobile/android-components` (Mozac, current API after the firefox-android repo archival)
- `mozilla/geckoview` (GeckoView Java/Kotlin API, especially `WebExtensionController`, `ContentBlockingController`, `GeckoRuntimeSettings`)

---

## Repository layout (locked)

```
AdBlockerBrowser/
├─ build.gradle.kts                      root, plugin classpath
├─ settings.gradle.kts                   include :browser, :sample
├─ gradle.properties                     android.useAndroidX=true, JVM args
├─ gradle/libs.versions.toml             version catalog
├─ docs/
│  └─ superpowers/
│     ├─ specs/2026-04-28-adfree-browser-design.md   (already committed)
│     └─ plans/2026-04-28-adfree-browser.md          (this file)
├─ browser/                              library module
│  ├─ build.gradle.kts
│  ├─ consumer-rules.pro
│  ├─ src/main/
│  │  ├─ AndroidManifest.xml             INTERNET perm + BrowserActivity
│  │  ├─ assets/easylist.txt             bundled fallback list
│  │  └─ kotlin/com/adfree/browser/
│  │     ├─ AdFreeBrowser.kt
│  │     ├─ BrowserConfig.kt
│  │     ├─ BrowserTheme.kt
│  │     ├─ BrowserActivity.kt
│  │     ├─ BrowserFragment.kt
│  │     ├─ ui/
│  │     │  ├─ BrowserScreen.kt
│  │     │  ├─ UrlBar.kt
│  │     │  ├─ Toolbar.kt
│  │     │  ├─ ProgressBar.kt
│  │     │  └─ AndroidEngineView.kt
│  │     ├─ engine/
│  │     │  ├─ EngineHolder.kt
│  │     │  └─ BrowserViewModel.kt
│  │     └─ adblock/
│  │        ├─ AdBlockManager.kt
│  │        ├─ UBlockInstaller.kt
│  │        └─ EasyListFallback.kt
│  ├─ src/test/kotlin/com/adfree/browser/
│  │  ├─ BrowserConfigParcelTest.kt
│  │  ├─ BrowserViewModelTest.kt
│  │  ├─ adblock/UBlockInstallerTest.kt
│  │  └─ adblock/EasyListFallbackTest.kt
│  └─ src/androidTest/kotlin/com/adfree/browser/
│     ├─ EngineHolderInstrumentedTest.kt
│     └─ AdBlockEndToEndTest.kt
└─ sample/                               demo app
   ├─ build.gradle.kts
   ├─ src/main/AndroidManifest.xml
   └─ src/main/kotlin/com/adfree/sample/
      └─ MainActivity.kt
```

---

## Task 0: Project scaffold

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle.properties`
- Create: `gradle/libs.versions.toml`
- Create: `.gitignore`

- [ ] **Step 1: Pull live Mozac + GeckoView docs**

Use Context7:
```
mcp__plugin_context7_context7__resolve-library-id query="mozilla-mobile/android-components"
mcp__plugin_context7_context7__resolve-library-id query="mozilla geckoview"
mcp__plugin_context7_context7__query-docs <id-from-above> "GeckoEngine init runtime WebExtensionController installBuiltIn ContentBlockingController"
```
Confirm the current Mozac coordinates and the latest stable Mozac + GeckoView versions. Update `libs.versions.toml` below if newer versions are available.

- [ ] **Step 2: Write `.gitignore`**

```
.gradle/
build/
local.properties
.idea/
*.iml
*.keystore
.DS_Store
captures/
.cxx/
.kotlin/
```

- [ ] **Step 3: Write `gradle/libs.versions.toml`**

```toml
[versions]
agp = "8.7.3"
kotlin = "2.1.0"
ksp = "2.1.0-1.0.29"
coreKtx = "1.15.0"
appcompat = "1.7.0"
lifecycle = "2.8.7"
activityCompose = "1.9.3"
composeBom = "2026.01.00"
fragment = "1.8.5"
mozac = "138.0.0"
geckoview = "138.0.20251201195436"
okhttp = "4.12.0"
coroutines = "1.9.0"
junit = "4.13.2"
robolectric = "4.14.1"
mockk = "1.13.13"
androidxTestRunner = "1.6.2"
androidxTestExt = "1.2.1"
espresso = "3.6.1"

[libraries]
androidx-core-ktx          = { module = "androidx.core:core-ktx",                       version.ref = "coreKtx" }
androidx-appcompat         = { module = "androidx.appcompat:appcompat",                 version.ref = "appcompat" }
androidx-fragment-ktx      = { module = "androidx.fragment:fragment-ktx",               version.ref = "fragment" }
androidx-lifecycle-runtime = { module = "androidx.lifecycle:lifecycle-runtime-ktx",     version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { module = "androidx.lifecycle:lifecycle-viewmodel-compose", version.ref = "lifecycle" }
androidx-activity-compose  = { module = "androidx.activity:activity-compose",           version.ref = "activityCompose" }
compose-bom                = { module = "androidx.compose:compose-bom",                 version.ref = "composeBom" }
compose-ui                 = { module = "androidx.compose.ui:ui" }
compose-ui-tooling         = { module = "androidx.compose.ui:ui-tooling" }
compose-ui-tooling-preview = { module = "androidx.compose.ui:ui-tooling-preview" }
compose-material3          = { module = "androidx.compose.material3:material3" }
compose-material-icons     = { module = "androidx.compose.material:material-icons-extended" }
mozac-browser-engine-gecko = { module = "org.mozilla.components:browser-engine-gecko",  version.ref = "mozac" }
mozac-concept-engine       = { module = "org.mozilla.components:concept-engine",        version.ref = "mozac" }
mozac-feature-session      = { module = "org.mozilla.components:feature-session",       version.ref = "mozac" }
mozac-feature-webcompat    = { module = "org.mozilla.components:feature-webcompat",     version.ref = "mozac" }
geckoview                  = { module = "org.mozilla.geckoview:geckoview",              version.ref = "geckoview" }
okhttp                     = { module = "com.squareup.okhttp3:okhttp",                  version.ref = "okhttp" }
coroutines-android         = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-android", version.ref = "coroutines" }
junit                      = { module = "junit:junit",                                   version.ref = "junit" }
robolectric                = { module = "org.robolectric:robolectric",                   version.ref = "robolectric" }
mockk                      = { module = "io.mockk:mockk",                                version.ref = "mockk" }
mockk-android              = { module = "io.mockk:mockk-android",                        version.ref = "mockk" }
coroutines-test            = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-test", version.ref = "coroutines" }
androidx-test-runner       = { module = "androidx.test:runner",                          version.ref = "androidxTestRunner" }
androidx-test-junit        = { module = "androidx.test.ext:junit",                       version.ref = "androidxTestExt" }
espresso-core              = { module = "androidx.test.espresso:espresso-core",          version.ref = "espresso" }

[plugins]
android-application = { id = "com.android.application",  version.ref = "agp" }
android-library     = { id = "com.android.library",      version.ref = "agp" }
kotlin-android      = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-parcelize    = { id = "org.jetbrains.kotlin.plugin.parcelize", version.ref = "kotlin" }
kotlin-compose      = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
```

If Step 1 reports newer versions for `mozac` or `geckoview`, replace the values above before continuing.

- [ ] **Step 4: Write `gradle.properties`**

```
org.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8
org.gradle.parallel=true
org.gradle.caching=true
android.useAndroidX=true
android.nonTransitiveRClass=true
kotlin.code.style=official
```

- [ ] **Step 5: Write `settings.gradle.kts`**

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.mozilla.org/maven2")
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://maven.mozilla.org/maven2")
    }
}
rootProject.name = "AdBlockerBrowser"
include(":browser", ":sample")
```

- [ ] **Step 6: Write root `build.gradle.kts`**

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.parcelize) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
```

- [ ] **Step 7: Verify Gradle sync**

Run: `./gradlew help`
Expected: `BUILD SUCCESSFUL` with no module errors. Modules will fail until Task 1; Gradle itself must initialize cleanly.

- [ ] **Step 8: Commit**

```bash
git add .gitignore gradle.properties settings.gradle.kts build.gradle.kts gradle/libs.versions.toml
git commit -m "chore: scaffold gradle root with version catalog"
```

---

## Task 1: `:browser` library module skeleton

**Files:**
- Create: `browser/build.gradle.kts`
- Create: `browser/consumer-rules.pro`
- Create: `browser/src/main/AndroidManifest.xml`

- [ ] **Step 1: Write `browser/build.gradle.kts`**

```kotlin
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.adfree.browser"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions { jvmTarget = "17" }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
    }

    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "/META-INF/LICENSE*",
        )
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)

    implementation(libs.mozac.concept.engine)
    implementation(libs.mozac.browser.engine.gecko)
    implementation(libs.mozac.feature.session)
    implementation(libs.mozac.feature.webcompat)
    implementation(libs.geckoview)

    implementation(libs.okhttp)
    implementation(libs.coroutines.android)

    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockk)
    testImplementation(libs.coroutines.test)

    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.mockk.android)
}
```

- [ ] **Step 2: Write `browser/consumer-rules.pro`**

```proguard
-keep class org.mozilla.** { *; }
-keep class com.adfree.browser.** { *; }
-dontwarn org.mozilla.**
```

- [ ] **Step 3: Write `browser/src/main/AndroidManifest.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

    <application>
        <activity
            android:name=".BrowserActivity"
            android:exported="false"
            android:configChanges="orientation|screenSize|keyboardHidden|smallestScreenSize|screenLayout|uiMode"
            android:theme="@style/Theme.AppCompat.DayNight.NoActionBar" />
    </application>
</manifest>
```

- [ ] **Step 4: Sync**

Run: `./gradlew :browser:help`
Expected: `BUILD SUCCESSFUL`. Mozac dependencies resolve from `maven.mozilla.org`. If resolution fails, re-check Task 0 Step 5 repository list.

- [ ] **Step 5: Commit**

```bash
git add browser/build.gradle.kts browser/consumer-rules.pro browser/src/main/AndroidManifest.xml
git commit -m "chore(browser): library module skeleton with Mozac/GeckoView deps"
```

---

## Task 2: `BrowserTheme` enum

**Files:**
- Create: `browser/src/main/kotlin/com/adfree/browser/BrowserTheme.kt`

- [ ] **Step 1: Write enum**

```kotlin
package com.adfree.browser

enum class BrowserTheme {
    Light,
    Dark,
    System,
}
```

- [ ] **Step 2: Commit**

```bash
git add browser/src/main/kotlin/com/adfree/browser/BrowserTheme.kt
git commit -m "feat(browser): add BrowserTheme enum"
```

---

## Task 3: `BrowserConfig` Parcelable + round-trip test

**Files:**
- Create: `browser/src/test/kotlin/com/adfree/browser/BrowserConfigParcelTest.kt`
- Create: `browser/src/main/kotlin/com/adfree/browser/BrowserConfig.kt`

- [ ] **Step 1: Write failing Robolectric test**

```kotlin
package com.adfree.browser

import android.os.Parcel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BrowserConfigParcelTest {
    @Test
    fun `round-trips through parcel preserving every field`() {
        val original = BrowserConfig(
            showUrlBar = false,
            showNavButtons = false,
            showShareButton = true,
            showRefreshButton = false,
            allowUrlEdit = true,
            enableJavaScript = false,
            enableAdBlock = false,
            theme = BrowserTheme.Dark,
            toolbarTitle = "Hello",
            userAgent = "MyAgent/1.0",
        )

        val parcel = Parcel.obtain()
        original.writeToParcel(parcel, 0)
        parcel.setDataPosition(0)
        val restored = BrowserConfig.CREATOR.createFromParcel(parcel)
        parcel.recycle()

        assertEquals(original, restored)
    }
}
```

- [ ] **Step 2: Run; expect compile failure**

Run: `./gradlew :browser:testDebugUnitTest --tests "com.adfree.browser.BrowserConfigParcelTest"`
Expected: compilation error — `BrowserConfig` does not exist.

- [ ] **Step 3: Implement `BrowserConfig`**

```kotlin
package com.adfree.browser

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class BrowserConfig(
    val showUrlBar: Boolean = true,
    val showNavButtons: Boolean = true,
    val showShareButton: Boolean = false,
    val showRefreshButton: Boolean = true,
    val allowUrlEdit: Boolean = false,
    val enableJavaScript: Boolean = true,
    val enableAdBlock: Boolean = true,
    val theme: BrowserTheme = BrowserTheme.System,
    val toolbarTitle: String? = null,
    val userAgent: String? = null,
) : Parcelable
```

- [ ] **Step 4: Run; expect pass**

Run: `./gradlew :browser:testDebugUnitTest --tests "com.adfree.browser.BrowserConfigParcelTest"`
Expected: 1 test passing.

- [ ] **Step 5: Commit**

```bash
git add browser/src/main/kotlin/com/adfree/browser/BrowserConfig.kt browser/src/test/kotlin/com/adfree/browser/BrowserConfigParcelTest.kt
git commit -m "feat(browser): add BrowserConfig parcelable with round-trip test"
```

---

## Task 4: `EasyListFallback` parser

Parses the EasyList plain-text format into structured rules. Only `||domain^`-style network rules and `! comments` are recognized in v1; element-hiding rules (`##selector`) are ignored — fallback path is network-only by design.

**Files:**
- Create: `browser/src/test/kotlin/com/adfree/browser/adblock/EasyListFallbackTest.kt`
- Create: `browser/src/main/kotlin/com/adfree/browser/adblock/EasyListFallback.kt`

- [ ] **Step 1: Write failing test**

```kotlin
package com.adfree.browser.adblock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EasyListFallbackTest {

    private val sample = """
        ! Title: EasyList tiny sample
        ! Version: test
        ||ads.example.com^
        ||tracker.test^${'$'}third-party
        ##.banner-ad
        @@||good.example.com^
        
        ||analytics.foo.bar^
    """.trimIndent()

    @Test
    fun `parses block rules, ignores comments, blanks, and cosmetic rules`() {
        val parser = EasyListFallback.parse(sample)

        assertEquals(3, parser.blockRules.size)
        assertTrue(parser.blockRules.any { it.host == "ads.example.com" })
        assertTrue(parser.blockRules.any { it.host == "tracker.test" })
        assertTrue(parser.blockRules.any { it.host == "analytics.foo.bar" })
    }

    @Test
    fun `respects allow-rule exceptions`() {
        val parser = EasyListFallback.parse(sample)

        assertTrue(parser.shouldBlock("https://ads.example.com/banner.png"))
        assertTrue(parser.shouldBlock("https://sub.ads.example.com/x.js"))
        assertFalse(parser.shouldBlock("https://good.example.com/x"))
        assertFalse(parser.shouldBlock("https://example.com/x"))
    }

    @Test
    fun `empty input yields zero rules and blocks nothing`() {
        val parser = EasyListFallback.parse("")
        assertEquals(0, parser.blockRules.size)
        assertFalse(parser.shouldBlock("https://anything.test"))
    }
}
```

- [ ] **Step 2: Run; expect failure**

Run: `./gradlew :browser:testDebugUnitTest --tests "com.adfree.browser.adblock.EasyListFallbackTest"`
Expected: compilation error.

- [ ] **Step 3: Implement parser**

```kotlin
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
```

- [ ] **Step 4: Run; expect 3 passes**

Run: `./gradlew :browser:testDebugUnitTest --tests "com.adfree.browser.adblock.EasyListFallbackTest"`
Expected: 3 passing.

- [ ] **Step 5: Bundle a real `easylist.txt`**

Create `browser/src/main/assets/easylist.txt` containing the truncated public EasyList. Fetch a copy at build prep time:

```bash
curl -L https://easylist.to/easylist/easylist.txt -o browser/src/main/assets/easylist.txt
```

This is a runtime data file; CC BY-SA 3.0 attribution must be added to a `LICENSES.md` at the repo root in a later task (Task 14).

- [ ] **Step 6: Commit**

```bash
git add browser/src/main/kotlin/com/adfree/browser/adblock/EasyListFallback.kt browser/src/test/kotlin/com/adfree/browser/adblock/EasyListFallbackTest.kt browser/src/main/assets/easylist.txt
git commit -m "feat(browser): EasyList parser + bundled fallback list"
```

---

## Task 5: `UBlockInstaller` — fetch uBO XPI

Encapsulates only the network/cache piece. `WebExtensionController.install()` is called from `AdBlockManager` (Task 7) since `WebExtensionController` requires a live `GeckoRuntime` and is awkward to mock in JVM unit tests.

**Files:**
- Create: `browser/src/test/kotlin/com/adfree/browser/adblock/UBlockInstallerTest.kt`
- Create: `browser/src/main/kotlin/com/adfree/browser/adblock/UBlockInstaller.kt`

- [ ] **Step 1: Write failing test**

```kotlin
package com.adfree.browser.adblock

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class UBlockInstallerTest {

    @get:Rule val tmp = TemporaryFolder()

    private fun mockClient(body: ByteArray, code: Int = 200): OkHttpClient {
        val client = mockk<OkHttpClient>()
        val call = mockk<Call>()
        every { client.newCall(any()) } returns call
        every { call.execute() } returns Response.Builder()
            .request(Request.Builder().url("https://addons.mozilla.org/test.xpi").build())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body(body.toResponseBody())
            .build()
        return client
    }

    @Test
    fun `downloads xpi to cache file when not present`() = runTest {
        val cache = File(tmp.root, "ublock.xpi")
        val installer = UBlockInstaller(client = mockClient("PK\u0003\u0004hello".toByteArray()), cacheFile = cache)

        val ok = installer.ensureCached(maxAgeMillis = Long.MAX_VALUE)

        assertTrue(ok)
        assertTrue(cache.exists())
        assertTrue(cache.length() > 0)
    }

    @Test
    fun `skips download when cached file is fresh`() = runTest {
        val cache = File(tmp.root, "ublock.xpi").apply {
            writeBytes(ByteArray(64))
            setLastModified(System.currentTimeMillis())
        }
        // OkHttpClient that explodes if used proves it isn't called.
        val client = mockk<OkHttpClient>(relaxed = false)
        val installer = UBlockInstaller(client = client, cacheFile = cache)

        val ok = installer.ensureCached(maxAgeMillis = 7L * 24 * 60 * 60 * 1000)

        assertTrue(ok)
    }

    @Test
    fun `returns false when server replies non-200`() = runTest {
        val cache = File(tmp.root, "ublock.xpi")
        val installer = UBlockInstaller(client = mockClient(ByteArray(0), code = 503), cacheFile = cache)

        val ok = installer.ensureCached(maxAgeMillis = Long.MAX_VALUE)

        assertFalse(ok)
        assertFalse(cache.exists())
    }
}
```

- [ ] **Step 2: Run; expect compile failure**

Run: `./gradlew :browser:testDebugUnitTest --tests "com.adfree.browser.adblock.UBlockInstallerTest"`

- [ ] **Step 3: Implement**

```kotlin
package com.adfree.browser.adblock

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

class UBlockInstaller(
    private val client: OkHttpClient,
    private val cacheFile: File,
    private val downloadUrl: String = DEFAULT_URL,
) {
    suspend fun ensureCached(maxAgeMillis: Long): Boolean = withContext(Dispatchers.IO) {
        if (cacheFile.exists() && System.currentTimeMillis() - cacheFile.lastModified() <= maxAgeMillis) {
            return@withContext true
        }
        runCatching {
            client.newCall(Request.Builder().url(downloadUrl).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val body = resp.body ?: return@use false
                cacheFile.parentFile?.mkdirs()
                val tmp = File(cacheFile.parentFile, cacheFile.name + ".part")
                tmp.outputStream().use { out -> body.byteStream().copyTo(out) }
                tmp.renameTo(cacheFile)
                true
            }
        }.getOrDefault(false)
    }

    fun cacheUri(): String = "file://${cacheFile.absolutePath}"

    companion object {
        const val DEFAULT_URL =
            "https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi"
        const val EXT_ID = "uBlock0@raymondhill.net"
    }
}
```

- [ ] **Step 4: Run; expect 3 passes**

Run: `./gradlew :browser:testDebugUnitTest --tests "com.adfree.browser.adblock.UBlockInstallerTest"`

- [ ] **Step 5: Commit**

```bash
git add browser/src/main/kotlin/com/adfree/browser/adblock/UBlockInstaller.kt browser/src/test/kotlin/com/adfree/browser/adblock/UBlockInstallerTest.kt
git commit -m "feat(browser): UBlockInstaller fetches and caches uBO XPI"
```

---

## Task 6: `EngineHolder` — singleton `GeckoRuntime` + Mozac engine

Wraps Mozac's `GeckoEngine` behind a process-singleton initialized lazily on first `get(context)`. `EngineSession`s are created per-screen and disposed by their owners.

**Verify Mozac API names against Context7 docs from Task 0 before coding** — class names below match Mozac 138.x at time of writing but Mozac is moving target.

**Files:**
- Create: `browser/src/main/kotlin/com/adfree/browser/engine/EngineHolder.kt`

- [ ] **Step 1: Implement**

```kotlin
package com.adfree.browser.engine

import android.content.Context
import mozilla.components.browser.engine.gecko.GeckoEngine
import mozilla.components.concept.engine.DefaultSettings
import mozilla.components.concept.engine.Engine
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
            trackingProtectionPolicy = mozilla.components.concept.engine.EngineSession
                .TrackingProtectionPolicy.recommended(),
        )
        return GeckoEngine(appContext, defaultSettings, runtime)
    }
}
```

- [ ] **Step 2: Verify it compiles**

Run: `./gradlew :browser:compileDebugKotlin`
Expected: success. If a Mozac symbol is missing, recheck the Context7 docs and adjust names (e.g. `DefaultSettings` may be in `mozilla.components.concept.engine.DefaultSettings` or moved).

- [ ] **Step 3: Commit**

```bash
git add browser/src/main/kotlin/com/adfree/browser/engine/EngineHolder.kt
git commit -m "feat(browser): EngineHolder singleton wrapping Mozac GeckoEngine"
```

---

## Task 7: `AdBlockManager` orchestrator

Drives uBO installation via `WebExtensionController` and falls back to EasyList if uBO fails. `WebExtensionController` is exposed by `engine.installWebExtension(...)` in Mozac (Engine extension API). Keep this class side-effecting — its branches are exercised through instrumented tests in Task 13.

**Files:**
- Create: `browser/src/main/kotlin/com/adfree/browser/adblock/AdBlockManager.kt`

- [ ] **Step 1: Implement**

```kotlin
package com.adfree.browser.adblock

import android.content.Context
import com.adfree.browser.engine.EngineHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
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
            id = UBlockInstaller.EXT_ID,
            url = installer.cacheUri(),
            onSuccess = { _: WebExtension -> onResult(Outcome.UBlockActive) },
            onError = { _, throwable ->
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
```

- [ ] **Step 2: Add `EasyListFilter` global hook**

Create `browser/src/main/kotlin/com/adfree/browser/adblock/EasyListFilter.kt`:

```kotlin
package com.adfree.browser.adblock

object EasyListFilter {
    @Volatile private var current: EasyListFallback? = null

    fun install(parsed: EasyListFallback) { current = parsed }

    fun shouldBlock(url: String): Boolean = current?.shouldBlock(url) ?: false
}
```

`EasyListFilter.shouldBlock` is consulted from `EngineSession`'s request observer in Task 9. (Pure URL-level hook; no cosmetic filtering.)

- [ ] **Step 3: Compile**

Run: `./gradlew :browser:compileDebugKotlin`
Expected: success. If `engine.installWebExtension` signature differs in the resolved Mozac version, adjust to that API (the Context7 docs from Task 0 are authoritative).

- [ ] **Step 4: Commit**

```bash
git add browser/src/main/kotlin/com/adfree/browser/adblock/AdBlockManager.kt browser/src/main/kotlin/com/adfree/browser/adblock/EasyListFilter.kt
git commit -m "feat(browser): AdBlockManager orchestrates uBO install with EasyList fallback"
```

---

## Task 8: `BrowserViewModel` + state test

**Files:**
- Create: `browser/src/test/kotlin/com/adfree/browser/BrowserViewModelTest.kt`
- Create: `browser/src/main/kotlin/com/adfree/browser/engine/BrowserViewModel.kt`

- [ ] **Step 1: Write failing test**

```kotlin
package com.adfree.browser

import com.adfree.browser.engine.BrowserViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserViewModelTest {

    @Test
    fun `initial state has no url and not loading`() {
        val vm = BrowserViewModel()
        val s = vm.state.value
        assertEquals("", s.url)
        assertFalse(s.loading)
        assertEquals(0, s.progress)
        assertFalse(s.canGoBack)
        assertFalse(s.canGoForward)
    }

    @Test
    fun `onLoadingStart sets loading and url`() = runTest {
        val vm = BrowserViewModel()
        vm.onLoadingStart("https://example.com")
        val s = vm.state.value
        assertTrue(s.loading)
        assertEquals("https://example.com", s.url)
        assertEquals(0, s.progress)
    }

    @Test
    fun `onProgress clamps 0-100`() {
        val vm = BrowserViewModel()
        vm.onProgress(150)
        assertEquals(100, vm.state.value.progress)
        vm.onProgress(-5)
        assertEquals(0, vm.state.value.progress)
    }

    @Test
    fun `onLoadingFinished resets loading and pegs progress to 100`() {
        val vm = BrowserViewModel()
        vm.onLoadingStart("https://x.test")
        vm.onLoadingFinished()
        val s = vm.state.value
        assertFalse(s.loading)
        assertEquals(100, s.progress)
    }

    @Test
    fun `onNavigationChanged updates back-forward flags`() {
        val vm = BrowserViewModel()
        vm.onNavigationChanged(canGoBack = true, canGoForward = false)
        val s = vm.state.value
        assertTrue(s.canGoBack)
        assertFalse(s.canGoForward)
    }
}
```

- [ ] **Step 2: Run; expect compile failure**

Run: `./gradlew :browser:testDebugUnitTest --tests "com.adfree.browser.BrowserViewModelTest"`

- [ ] **Step 3: Implement**

```kotlin
package com.adfree.browser.engine

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class BrowserViewModel : ViewModel() {

    data class State(
        val url: String = "",
        val title: String = "",
        val loading: Boolean = false,
        val progress: Int = 0,
        val canGoBack: Boolean = false,
        val canGoForward: Boolean = false,
        val errorMessage: String? = null,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state

    fun onLoadingStart(url: String) = _state.update {
        it.copy(url = url, loading = true, progress = 0, errorMessage = null)
    }

    fun onProgress(value: Int) = _state.update {
        it.copy(progress = value.coerceIn(0, 100))
    }

    fun onTitleChanged(title: String) = _state.update { it.copy(title = title) }

    fun onLoadingFinished() = _state.update {
        it.copy(loading = false, progress = 100)
    }

    fun onNavigationChanged(canGoBack: Boolean, canGoForward: Boolean) = _state.update {
        it.copy(canGoBack = canGoBack, canGoForward = canGoForward)
    }

    fun onError(message: String) = _state.update {
        it.copy(loading = false, errorMessage = message)
    }
}
```

- [ ] **Step 4: Run; expect pass**

Run: `./gradlew :browser:testDebugUnitTest --tests "com.adfree.browser.BrowserViewModelTest"`

- [ ] **Step 5: Commit**

```bash
git add browser/src/main/kotlin/com/adfree/browser/engine/BrowserViewModel.kt browser/src/test/kotlin/com/adfree/browser/BrowserViewModelTest.kt
git commit -m "feat(browser): BrowserViewModel with state machine + tests"
```

---

## Task 9: `AndroidEngineView` Compose wrapper + request observer wiring

Wraps Mozac's `EngineView` inside an `AndroidView`. Hooks `EngineSession.Observer` to feed `BrowserViewModel`, and wires `EasyListFilter.shouldBlock` into the request interceptor when no WebExtension is active.

**Files:**
- Create: `browser/src/main/kotlin/com/adfree/browser/ui/AndroidEngineView.kt`

- [ ] **Step 1: Implement**

```kotlin
package com.adfree.browser.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.adfree.browser.adblock.EasyListFilter
import com.adfree.browser.engine.BrowserViewModel
import com.adfree.browser.engine.EngineHolder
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
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            val engine = EngineHolder.get(ctx)
            val session = engine.createSession()
            session.settings.javascriptEnabled = enableJavaScript
            userAgent?.let { session.settings.userAgentString = it }

            if (enableAdBlock) {
                session.settings.requestInterceptor = object : RequestInterceptor {
                    override fun onLoadRequest(
                        engineSession: EngineSession,
                        uri: String,
                        lastUri: String?,
                        hasUserGesture: Boolean,
                        isSameDomain: Boolean,
                        isRedirect: Boolean,
                        isDirectNavigation: Boolean,
                        isSubframeRequest: Boolean,
                    ): RequestInterceptor.InterceptionResponse? {
                        return if (EasyListFilter.shouldBlock(uri)) {
                            RequestInterceptor.InterceptionResponse.Content(
                                data = "",
                                mimeType = "text/plain",
                                encoding = "UTF-8",
                            )
                        } else null
                    }
                }
            }

            session.register(object : EngineSession.Observer {
                override fun onLoadingStateChange(loading: Boolean) {
                    if (loading) viewModel.onLoadingStart(session.currentUrl())
                    else viewModel.onLoadingFinished()
                }
                override fun onProgress(progress: Int) = viewModel.onProgress(progress)
                override fun onTitleChange(title: String) = viewModel.onTitleChanged(title)
                override fun onNavigationStateChange(canGoBack: Boolean?, canGoForward: Boolean?) {
                    viewModel.onNavigationChanged(canGoBack == true, canGoForward == true)
                }
            })

            session.loadUrl(url)
            GeckoEngineView(ctx).apply { render(session) }
        },
    )
}

private fun EngineSession.currentUrl(): String =
    runCatching { this.toString() }.getOrDefault("")
```

> **Implementer note:** Mozac's `EngineSession.Observer` interface signature drifts version-to-version. Override every method present in the version resolved by Gradle; the Context7 docs from Task 0 are authoritative. Add `override fun ...` no-ops as needed.

- [ ] **Step 2: Compile check**

Run: `./gradlew :browser:compileDebugKotlin`
Expected: success or a small set of `Observer` overrides to add. Add any missing no-op overrides until it compiles.

- [ ] **Step 3: Commit**

```bash
git add browser/src/main/kotlin/com/adfree/browser/ui/AndroidEngineView.kt
git commit -m "feat(browser): AndroidEngineView wraps Mozac engine, wires EasyList interceptor"
```

---

## Task 10: Compose UI — `UrlBar`, `Toolbar`, `ProgressBar`

**Files:**
- Create: `browser/src/main/kotlin/com/adfree/browser/ui/UrlBar.kt`
- Create: `browser/src/main/kotlin/com/adfree/browser/ui/Toolbar.kt`
- Create: `browser/src/main/kotlin/com/adfree/browser/ui/ProgressBar.kt`

- [ ] **Step 1: Implement `UrlBar.kt`**

```kotlin
package com.adfree.browser.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun UrlBar(
    url: String,
    editable: Boolean,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!editable) {
        Text(text = url, modifier = modifier.padding(12.dp))
        return
    }
    var text by remember(url) { mutableStateOf(url) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        singleLine = true,
        modifier = modifier.fillMaxWidth().padding(8.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { onSubmit(text) }),
    )
}
```

- [ ] **Step 2: Implement `Toolbar.kt`**

```kotlin
package com.adfree.browser.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun Toolbar(
    canGoBack: Boolean,
    canGoForward: Boolean,
    showNav: Boolean,
    showRefresh: Boolean,
    showShare: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onRefresh: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth()) {
        if (showNav) {
            IconButton(onClick = onBack, enabled = canGoBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
            }
            IconButton(onClick = onForward, enabled = canGoForward) {
                Icon(Icons.Filled.ArrowForward, contentDescription = "Forward")
            }
        }
        if (showRefresh) {
            IconButton(onClick = onRefresh) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
            }
        }
        if (showShare) {
            IconButton(onClick = onShare) {
                Icon(Icons.Filled.Share, contentDescription = "Share")
            }
        }
    }
}
```

- [ ] **Step 3: Implement `ProgressBar.kt`**

```kotlin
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
```

- [ ] **Step 4: Compile**

Run: `./gradlew :browser:compileDebugKotlin`
Expected: success.

- [ ] **Step 5: Commit**

```bash
git add browser/src/main/kotlin/com/adfree/browser/ui/UrlBar.kt browser/src/main/kotlin/com/adfree/browser/ui/Toolbar.kt browser/src/main/kotlin/com/adfree/browser/ui/ProgressBar.kt
git commit -m "feat(browser): Compose UrlBar, Toolbar, ProgressBar"
```

---

## Task 11: `BrowserScreen` — Compose root

**Files:**
- Create: `browser/src/main/kotlin/com/adfree/browser/ui/BrowserScreen.kt`

- [ ] **Step 1: Implement**

```kotlin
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
                modifier = Modifier.weight(1f),
            )
            Toolbar(
                canGoBack = state.canGoBack,
                canGoForward = state.canGoForward,
                showNav = config.showNavButtons,
                showRefresh = config.showRefreshButton,
                showShare = config.showShareButton,
                onBack = onCloseRequest,
                onForward = {},
                onRefresh = { currentUrl = currentUrl }, // placeholder; real reload wired in Task 13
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
```

- [ ] **Step 2: Compile**

Run: `./gradlew :browser:compileDebugKotlin`

- [ ] **Step 3: Commit**

```bash
git add browser/src/main/kotlin/com/adfree/browser/ui/BrowserScreen.kt
git commit -m "feat(browser): BrowserScreen Compose root"
```

---

## Task 12: `BrowserActivity` + `AdFreeBrowser` entry + `BrowserFragment`

**Files:**
- Create: `browser/src/main/kotlin/com/adfree/browser/BrowserActivity.kt`
- Create: `browser/src/main/kotlin/com/adfree/browser/AdFreeBrowser.kt`
- Create: `browser/src/main/kotlin/com/adfree/browser/BrowserFragment.kt`

- [ ] **Step 1: Implement `BrowserActivity.kt`**

```kotlin
package com.adfree.browser

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.adfree.browser.adblock.AdBlockManager
import com.adfree.browser.ui.BrowserScreen

class BrowserActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL).orEmpty()
        val config = intent.getParcelableExtra(EXTRA_CONFIG, BrowserConfig::class.java)
            ?: BrowserConfig()

        if (config.enableAdBlock) {
            AdBlockManager(applicationContext).bootstrap { /* logged via Timber later if added */ }
        }

        setContent {
            BrowserScreen(
                initialUrl = url,
                config = config,
                onCloseRequest = { finish() },
            )
        }
    }

    companion object {
        const val EXTRA_URL = "com.adfree.browser.EXTRA_URL"
        const val EXTRA_CONFIG = "com.adfree.browser.EXTRA_CONFIG"
    }
}
```

> **Note for API 33+:** `getParcelableExtra(name, clazz)` is required since `getParcelableExtra(name)` is deprecated. Library minSdk is 26, so on older devices fall back via:
> ```kotlin
> @Suppress("DEPRECATION")
> intent.getParcelableExtra<BrowserConfig>(EXTRA_CONFIG)
> ```
> Wrap with `if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(EXTRA_CONFIG, BrowserConfig::class.java) else @Suppress("DEPRECATION") intent.getParcelableExtra(EXTRA_CONFIG)`.

- [ ] **Step 2: Implement `AdFreeBrowser.kt`**

```kotlin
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
```

- [ ] **Step 3: Implement `BrowserFragment.kt`**

```kotlin
package com.adfree.browser

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import com.adfree.browser.adblock.AdBlockManager
import com.adfree.browser.ui.BrowserScreen

class BrowserFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val args = requireArguments()
        val url = args.getString(ARG_URL).orEmpty()
        val config = args.getParcelable<BrowserConfig>(ARG_CONFIG) ?: BrowserConfig()

        if (config.enableAdBlock) {
            AdBlockManager(requireContext().applicationContext).bootstrap()
        }
        return ComposeView(requireContext()).apply {
            setContent {
                BrowserScreen(
                    initialUrl = url,
                    config = config,
                    onCloseRequest = {
                        parentFragmentManager.popBackStack()
                    },
                )
            }
        }
    }

    companion object {
        private const val ARG_URL = "url"
        private const val ARG_CONFIG = "config"
        fun newInstance(url: String, config: BrowserConfig = BrowserConfig()): BrowserFragment =
            BrowserFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_URL, url)
                    putParcelable(ARG_CONFIG, config)
                }
            }
    }
}
```

- [ ] **Step 4: Compile**

Run: `./gradlew :browser:assembleDebug`
Expected: success — `.aar` produced.

- [ ] **Step 5: Commit**

```bash
git add browser/src/main/kotlin/com/adfree/browser/BrowserActivity.kt browser/src/main/kotlin/com/adfree/browser/AdFreeBrowser.kt browser/src/main/kotlin/com/adfree/browser/BrowserFragment.kt
git commit -m "feat(browser): public AdFreeBrowser entry, Activity, Fragment"
```

---

## Task 13: `:sample` app + reload wiring

The sample app is the reload/refresh integration test bench. To reload the actual `EngineSession`, the screen needs a session-level reload trigger (a `MutableSharedFlow` or callback hoisted from `BrowserScreen`). This task adds the wiring AND the demo app together — they're two halves of the same iteration.

**Files:**
- Modify: `browser/src/main/kotlin/com/adfree/browser/ui/BrowserScreen.kt:1-90`
- Modify: `browser/src/main/kotlin/com/adfree/browser/ui/AndroidEngineView.kt:1-90`
- Create: `sample/build.gradle.kts`
- Create: `sample/src/main/AndroidManifest.xml`
- Create: `sample/src/main/kotlin/com/adfree/sample/MainActivity.kt`
- Create: `sample/src/main/res/values/strings.xml`
- Create: `sample/src/main/res/values/themes.xml`

- [ ] **Step 1: Hoist a `reloadSignal` and `forwardSignal` into `BrowserScreen`**

Replace `BrowserScreen.kt` from Task 11 with:

```kotlin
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
```

- [ ] **Step 2: Update `AndroidEngineView` to consume signals**

Add three `SharedFlow<Unit>` parameters and collect them via `LaunchedEffect`. Replace Task 9's file with:

```kotlin
package com.adfree.browser.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val session = remember {
        val engine = EngineHolder.get(ctx)
        engine.createSession().apply {
            settings.javascriptEnabled = enableJavaScript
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
```

- [ ] **Step 3: Compile**

Run: `./gradlew :browser:compileDebugKotlin`

- [ ] **Step 4: Write `sample/build.gradle.kts`**

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.adfree.sample"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.adfree.sample"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = false
        }
    }
}

dependencies {
    implementation(project(":browser"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
}
```

- [ ] **Step 5: `sample/src/main/AndroidManifest.xml`**

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <application
        android:allowBackup="true"
        android:label="@string/app_name"
        android:theme="@style/Theme.Sample">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

- [ ] **Step 6: `sample/src/main/res/values/strings.xml`**

```xml
<resources>
    <string name="app_name">AdFreeBrowser Sample</string>
</resources>
```

- [ ] **Step 7: `sample/src/main/res/values/themes.xml`**

```xml
<resources>
    <style name="Theme.Sample" parent="Theme.AppCompat.DayNight.NoActionBar" />
</resources>
```

- [ ] **Step 8: `sample/src/main/kotlin/com/adfree/sample/MainActivity.kt`**

```kotlin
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
```

- [ ] **Step 9: Build sample APK**

Run: `./gradlew :sample:assembleDebug`
Expected: success.

- [ ] **Step 10: Install on device/emulator and smoke test**

```bash
./gradlew :sample:installDebug
adb shell am start -n com.adfree.sample/.MainActivity
```

Tap each button. For each: confirm activity launches, page loads, URL bar / nav buttons / share visibility match the `BrowserConfig`. On the ad-heavy site (cnet, speedtest), confirm visibly fewer ads vs stock System WebView.

- [ ] **Step 11: Commit**

```bash
git add browser/src/main/kotlin/com/adfree/browser/ui/BrowserScreen.kt browser/src/main/kotlin/com/adfree/browser/ui/AndroidEngineView.kt sample/
git commit -m "feat(sample): demo app exercising every BrowserConfig permutation"
```

---

## Task 14: Instrumented end-to-end ad-block test

**Files:**
- Create: `browser/src/androidTest/kotlin/com/adfree/browser/EngineHolderInstrumentedTest.kt`
- Create: `browser/src/androidTest/kotlin/com/adfree/browser/AdBlockEndToEndTest.kt`
- Create: `LICENSES.md`

- [ ] **Step 1: `EngineHolderInstrumentedTest.kt`**

```kotlin
package com.adfree.browser

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.adfree.browser.engine.EngineHolder
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EngineHolderInstrumentedTest {
    @Test
    fun returnsSameEngineInstanceAcrossCalls() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val first = EngineHolder.get(ctx)
        val second = EngineHolder.get(ctx)
        assertSame(first, second)
    }
}
```

- [ ] **Step 2: `AdBlockEndToEndTest.kt`**

```kotlin
package com.adfree.browser

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.adfree.browser.adblock.EasyListFallback
import com.adfree.browser.adblock.EasyListFilter
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdBlockEndToEndTest {
    @Test
    fun filterBlocksKnownTrackerHostFromBundledList() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val text = ctx.assets.open("easylist.txt").bufferedReader().use { it.readText() }
        EasyListFilter.install(EasyListFallback.parse(text))

        val blockedExamples = listOf(
            "https://doubleclick.net/ads/x.js",
            "https://googleadservices.com/pagead/conversion.js",
        )
        blockedExamples.forEach { url ->
            assertTrue("expected $url to be blocked", EasyListFilter.shouldBlock(url))
        }
    }
}
```

> If the bundled `easylist.txt` does not include those exact hosts, replace with hosts that ARE in the file (e.g. `grep '^||' assets/easylist.txt | head`). The point of this test is end-to-end wiring — assets read, parser invoked, filter applied — not specific list contents.

- [ ] **Step 3: `LICENSES.md`**

```markdown
# Third-party licenses

## EasyList (`browser/src/main/assets/easylist.txt`)
- License: CC BY-SA 3.0 — https://creativecommons.org/licenses/by-sa/3.0/
- Source: https://easylist.to/easylist/easylist.txt
- This file is data consumed by the library; no source code is derived from it.

## uBlock Origin
- License: GPL-3.0
- This library does NOT bundle uBlock Origin. At runtime the library downloads the
  signed XPI from `https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi`
  on the end-user's device and installs it via the Mozilla GeckoView WebExtension API.
  The library distributes zero GPL-3.0 code.

## Mozilla GeckoView and Mozilla Android Components
- License: MPL-2.0 — https://www.mozilla.org/en-US/MPL/2.0/

## This library (`browser/`)
- License: MPL-2.0
```

- [ ] **Step 4: Run instrumented tests on device/emulator**

```bash
./gradlew :browser:connectedDebugAndroidTest
```
Expected: 2 tests passing.

- [ ] **Step 5: Commit**

```bash
git add browser/src/androidTest LICENSES.md
git commit -m "test(browser): instrumented engine + adblock smoke tests; add LICENSES"
```

---

## Task 15: README

**Files:**
- Create: `README.md`
- Create: `browser/README.md`

- [ ] **Step 1: Write root `README.md`**

```markdown
# AdFreeBrowser

Reusable Android library that wraps GeckoView with runtime-installed uBlock Origin
plus an EasyList fallback. Drop-in browser for your app — one call, one screen.

## Quick start

```kotlin
dependencies {
    implementation(project(":browser")) // or your published .aar coordinate
}
```

```kotlin
AdFreeBrowser.open(this, "https://example.com")
```

With config:

```kotlin
AdFreeBrowser.open(
    this,
    "https://example.com",
    BrowserConfig(
        showUrlBar = false,
        showShareButton = true,
        theme = BrowserTheme.Dark,
    ),
)
```

## Inline embed

```kotlin
supportFragmentManager.beginTransaction()
    .replace(R.id.container, BrowserFragment.newInstance("https://example.com"))
    .commit()
```

## License

MPL-2.0. See `LICENSES.md` for third-party components.

## APK size

GeckoView adds ~30–50 MB per ABI. The sample module enables ABI splits — copy that
config into your consumer app to keep per-device APKs small.
```

- [ ] **Step 2: Write `browser/README.md`**

```markdown
# :browser

Library module. See repo-root README for usage. Public API:

- `AdFreeBrowser.open(context, url, config)` — launch standalone browser activity
- `BrowserFragment.newInstance(url, config)` — inline embed
- `BrowserConfig` — Parcelable toggles (URL bar, theme, JS, ad block, etc.)
- `BrowserTheme` — `Light` / `Dark` / `System`

Ad-blocking precedence:
1. Fetch + install uBlock Origin (signed XPI from addons.mozilla.org) on first run.
2. On any failure, activate EasyList-based network filter via `RequestInterceptor`.
```

- [ ] **Step 3: Commit**

```bash
git add README.md browser/README.md
git commit -m "docs: add README for repo + library module"
```

---

## Self-review checklist

**Spec coverage (cross-checked against `2026-04-28-adfree-browser-design.md`):**

| Spec section | Implementing task |
|---|---|
| Engine choice (GeckoView + Mozac) | Task 1 deps, Task 6 EngineHolder |
| Ad-blocking primary path (runtime uBO fetch) | Task 5 UBlockInstaller, Task 7 AdBlockManager |
| Fallback (EasyList + ContentBlockingController/RequestInterceptor) | Task 4 parser, Task 9 + Task 13 interceptor wiring, Task 7 fallback activation |
| Ephemeral profile / no persistence | Task 6 `aboutConfigEnabled(false)` + DefaultSettings |
| Public API: `AdFreeBrowser.open` | Task 12 |
| Public API: `BrowserConfig` Parcelable | Task 3 |
| Public API: `BrowserFragment` | Task 12 |
| Lifecycle (singleton runtime, per-screen sessions) | Task 6, Task 9, Task 13 |
| Error handling (URL validation) | Task 12 `AdFreeBrowser.open` `require(...)` |
| Error handling (network failure → fallback) | Task 7 `AdBlockManager.bootstrap` branches |
| Test strategy: unit | Tasks 3, 4, 5, 8 |
| Test strategy: instrumented | Task 14 |
| Test strategy: manual via :sample | Task 13 |
| ABI splits | Task 13 sample build.gradle |
| License posture (LICENSES.md, no GPL bundle) | Task 14 |

**Placeholder scan:** No "TBD"/"TODO"/"add appropriate" remain. Two implementer-side notes that aren't placeholders:
- Task 0 Step 1 instructs verifying Mozac/GeckoView API signatures via Context7 — necessary because these libraries shift between versions.
- Task 9 / Task 13 note that `EngineSession.Observer` overrides may need adjustment to match the resolved Mozac version. Documented as a real-world caveat, not deferred design.

**Type consistency:** `BrowserConfig` field names used in Task 3 are referenced identically in Tasks 11, 12, 13. `BrowserViewModel.State` field names from Task 8 are referenced identically in Task 11/13. `EasyListFallback`/`EasyListFilter`/`UBlockInstaller`/`AdBlockManager` symbol names are consistent across Tasks 4–7, 9, 13.

---

## Done definition

- All 15 tasks committed.
- `./gradlew :browser:testDebugUnitTest :browser:assembleDebug :sample:assembleDebug` green.
- `./gradlew :browser:connectedDebugAndroidTest` green on a device or emulator.
- Sample app installed and manually verified: each `BrowserConfig` permutation behaves correctly; ad-heavy site shows reduced ads vs stock WebView.
- `LICENSES.md` and `README.md` present.
