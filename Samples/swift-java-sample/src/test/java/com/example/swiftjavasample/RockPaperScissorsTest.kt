package com.example.swiftjavasample

import com.example.swiftjavasample.bindings.Hand
import com.example.swiftjavasample.bindings.Outcome
import com.example.swiftjavasample.bindings.RockPaperScissors
import org.junit.Assert.assertEquals
import org.junit.Test
import org.swift.swiftkit.core.SwiftArena

class RockPaperScissorsTest {
    @Test
    fun returnsBothHandsInTheSwiftRound() {
        SwiftArena.ofConfined().use { arena ->
            val round = RockPaperScissors.resolve(Hand.rock(arena), Hand.scissors(arena), arena)
            assertEquals(Hand.Discriminator.ROCK, round.getPlayer(arena).discriminator)
            assertEquals(Hand.Discriminator.SCISSORS, round.getOpponent(arena).discriminator)
        }
    }

    @Test
    fun readsWinDrawAndLossFromSwift() {
        SwiftArena.ofConfined().use { arena ->
            val rock = Hand.rock(arena)
            val win = RockPaperScissors.resolve(rock, Hand.scissors(arena), arena)
            val draw = RockPaperScissors.resolve(rock, rock, arena)
            val loss = RockPaperScissors.resolve(rock, Hand.paper(arena), arena)

            assertEquals(Outcome.Discriminator.WIN, win.getOutcome(arena).discriminator)
            assertEquals(Outcome.Discriminator.DRAW, draw.getOutcome(arena).discriminator)
            assertEquals(Outcome.Discriminator.LOSS, loss.getOutcome(arena).discriminator)
        }
    }
}
