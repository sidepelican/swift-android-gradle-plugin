package com.example.androidswiftapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.androidswiftapp.ui.theme.AndroidSwiftAppTheme
import java.time.Instant
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AndroidSwiftAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MyContent(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun MyContent(modifier: Modifier = Modifier) {
    val result = SwiftBridge.add(40, 2)
    val timestamp = DateTimeFormatter.ISO_INSTANT.format(
        Instant.ofEpochSecond(SwiftBridge.currentUnixTimestamp())
    )
    Column(modifier = modifier) {
        Text(text = "Result from Swift: $result")
        Text(text = "Timestamp from Swift: $timestamp")
    }
}
