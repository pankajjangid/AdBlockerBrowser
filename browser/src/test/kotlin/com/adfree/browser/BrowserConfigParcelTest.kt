package com.adfree.browser

import android.os.Build
import android.os.Parcel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU])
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
        parcel.writeParcelable(original, 0)
        parcel.setDataPosition(0)
        val restored = parcel.readParcelable(
            BrowserConfig::class.java.classLoader,
            BrowserConfig::class.java,
        )
        parcel.recycle()

        assertEquals(original, restored)
    }
}
