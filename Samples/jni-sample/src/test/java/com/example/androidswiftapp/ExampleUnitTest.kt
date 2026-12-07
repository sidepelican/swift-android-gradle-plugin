package com.example.androidswiftapp

import org.junit.Test

import org.junit.Assert.*

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    fun callsSwiftThroughJni() {
        assertEquals(42, SwiftBridge.add(19, 23))
        assertEquals(Int.MIN_VALUE, SwiftBridge.add(Int.MAX_VALUE, 1))
    }

    @Test
    fun returnsCurrentUnixTimestampInSeconds() {
        val before = System.currentTimeMillis() / 1_000L
        val timestamp = SwiftBridge.currentUnixTimestamp()
        val after = System.currentTimeMillis() / 1_000L
        assertTrue("Expected $timestamp to be within $before..$after", timestamp in before..after)
    }
}
