package com.example.androidswiftapp

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        // Context of the app under test.
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.example.androidswiftapp", appContext.packageName)
    }

    @Test
    fun callsSwiftThroughJni() {
        assertEquals(42, SwiftBridge.add(19, 23))
        assertEquals(5, SwiftBridge.add(-3, 8))
    }
}
