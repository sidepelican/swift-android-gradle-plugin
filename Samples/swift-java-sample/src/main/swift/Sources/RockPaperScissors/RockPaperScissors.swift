public enum Hand {
    case rock, paper, scissors
}

public enum Outcome {
    case win, draw, loss
}

public struct Round {
    public let player: Hand
    public let opponent: Hand
    public let outcome: Outcome
}

public func play(_ player: Hand) -> Round {
    let opponent = [Hand.rock, .paper, .scissors].randomElement()!
    return resolve(player, opponent)
}

public func resolve(_ player: Hand, _ opponent: Hand) -> Round {
    let outcome: Outcome = switch (player, opponent) {
    case (.rock, .scissors), (.paper, .rock), (.scissors, .paper):
        .win
    case (.rock, .rock), (.paper, .paper), (.scissors, .scissors):
        .draw
    default:
        .loss
    }
    return Round(player: player, opponent: opponent, outcome: outcome)
}
