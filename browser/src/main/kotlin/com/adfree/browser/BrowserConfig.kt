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
