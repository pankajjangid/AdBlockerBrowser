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
