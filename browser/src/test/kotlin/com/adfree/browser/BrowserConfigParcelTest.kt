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
