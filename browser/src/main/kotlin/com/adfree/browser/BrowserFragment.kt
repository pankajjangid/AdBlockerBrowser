package com.adfree.browser

import android.os.Build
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
        val config = readConfig(args) ?: BrowserConfig()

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

    private fun readConfig(args: Bundle): BrowserConfig? =
        if (Build.VERSION.SDK_INT >= 33) {
            args.getParcelable(ARG_CONFIG, BrowserConfig::class.java)
        } else {
            @Suppress("DEPRECATION")
            args.getParcelable(ARG_CONFIG)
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
