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
