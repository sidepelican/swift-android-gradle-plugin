package com.example.swiftjavasample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.swiftjavasample.bindings.Hand
import com.example.swiftjavasample.bindings.Outcome
import com.example.swiftjavasample.bindings.RockPaperScissors
import com.example.swiftjavasample.bindings.Round

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Scaffold { padding ->
                    GameScreen(Modifier.padding(padding))
                }
            }
        }
    }
}

@Composable
private fun GameScreen(modifier: Modifier = Modifier) {
    var round by remember { mutableStateOf<Round?>(null) }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Rock, paper, scissors", style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                round = RockPaperScissors.play(Hand.rock())
            }) {
                Text(Hand.rock().label())
            }
            Button(onClick = {
                round = RockPaperScissors.play(Hand.paper())
            }) {
                Text(Hand.paper().label())
            }
            Button(onClick = {
                round = RockPaperScissors.play(Hand.scissors())
            }) {
                Text(Hand.scissors().label())
            }
        }
        round?.let {
            Text("You: ${it.player.label()}")
            Text("Opponent: ${it.opponent.label()}")
            val result = when (it.outcome.case) {
                is Outcome.WinCase -> "You win!"
                is Outcome.DrawCase -> "It’s a draw."
                is Outcome.LossCase -> "You lose."
            }
            Text(
                result,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

private fun Hand.label() = when (this.case) {
    is Hand.PaperCase -> "Paper"
    is Hand.RockCase -> "Rock"
    is Hand.ScissorsCase -> "Scissors"
}
