# Shah's Poker

A desktop Texas Hold'em game written in Java with Swing. You play against two bots with
different styles, and you win by knocking both of them out.

![A hand in progress in Shah's Poker](docs/screenshot.png)

I originally built this as my final project for CIS 1200 at the University of Pennsylvania.

## Features

- Full hands of three-player limit Hold'em: blinds, a rotating dealer button, four betting
  rounds, showdowns and split pots
- Two bots: an aggressive one that never folds and raises at random, and a conservative one
  that only continues with a pair or a high card
- A hand evaluator that finds the best five-card hand out of seven and breaks ties by kicker
- Save and load at any point on your turn or between hands, using a readable text format
- Save files are fully checked before loading, so a damaged file shows an error and leaves the
  current game untouched

## Running it

You need JDK 17 or newer. Maven is downloaded automatically by the included wrapper.

```sh
./mvnw package
java -jar target/shahs-poker.jar
```

On Windows, use `mvnw.cmd package` (`.\mvnw.cmd package` in PowerShell) for the first step.

Run the tests with `./mvnw test`.

## House rules

- Everyone starts with 1,000 chips. The blinds are 10 and 20.
- Every bet or raise is exactly 20, with at most three per round. The big blind counts as the
  first one before the flop.
- Nobody can put more into a hand than the smallest stack at the table, so there are no side
  pots.
- A player with fewer than 20 chips at the start of a hand is out.

## How it's organized

The game rules have no dependency on Swing, so they can be tested without a window.

| Part | Classes |
| --- | --- |
| Game state and rules | `PokerGame`, `Phase`, `Action` |
| Cards and hand ranking | `Card`, `Rank`, `Suit`, `Deck`, `HandEvaluator`, `HandValue` |
| Players | `Player`, `HumanPlayer`, `AggressiveAI`, `ConservativeAI` |
| Saving and loading | `GameFileIO` |
| Interface | `Main`, `RunShahsPoker`, `TablePanel` |

Each player type extends `Player` and implements `decideAction(GameView)`. `GameView` is a
read-only interface that exposes only the shared cards, the pot, the amount to call and whether
a raise is allowed. To add a new bot, write another `Player` subclass, seat it in `PokerGame`,
and add its type to `GameFileIO` so it can be saved.

The JUnit tests cover hand rankings and tie-breaks, betting rules, eliminations, invalid save
files, and random games that are saved and reloaded after every move.

## Rules references

- [Bicycle: Texas Hold'em](https://bicyclecards.com/how-to-play/texas-holdem-poker)
- [Poker.org: How to play Texas Hold'em](https://www.poker.org/poker-strategy/how-to-play-texas-holdem/)
