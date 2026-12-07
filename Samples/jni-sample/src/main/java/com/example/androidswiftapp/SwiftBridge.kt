package com.example.androidswiftapp

object SwiftBridge {
    init {
        System.loadLibrary("AndroidSwiftJNI")
    }

    external fun add(left: Int, right: Int): Int

    external fun currentUnixTimestamp(): Long
}
