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
