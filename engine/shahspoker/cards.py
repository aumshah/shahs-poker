"""Playing cards, stored as integers from 0 to 51.

card = 4 * rank + suit, where ranks 0-12 are 2 to ace and suits 0-3 are clubs, diamonds,
hearts and spades. Sorting cards therefore sorts them by rank. Suits have no ranking in
Hold'em; their numbers are only labels.
"""

from collections.abc import Iterable
from random import Random

RANKS = "23456789TJQKA"
SUITS = "cdhs"
DECK_SIZE = len(RANKS) * len(SUITS)


def make_card(rank: int, suit: int) -> int:
    if not 0 <= rank < len(RANKS):
        raise ValueError(f"Invalid rank: {rank}")
    if not 0 <= suit < len(SUITS):
        raise ValueError(f"Invalid suit: {suit}")
    return rank * 4 + suit


def rank_of(card: int) -> int:
    return card // 4


def suit_of(card: int) -> int:
    return card % 4


def parse_card(card_str: str) -> int:
    """Turn text such as "Ah" or "Tc" into a card."""
    if len(card_str) != 2 or card_str[0] not in RANKS or card_str[1] not in SUITS:
        raise ValueError(f"Invalid card string: {card_str!r}")
    return make_card(RANKS.index(card_str[0]), SUITS.index(card_str[1]))


def card_to_string(card: int) -> str:
    if not 0 <= card < DECK_SIZE:
        raise ValueError(f"Invalid card: {card}")
    return RANKS[rank_of(card)] + SUITS[suit_of(card)]


class Deck:
    """Cards to deal from: a shuffled full deck, or a preset order for tests."""

    def __init__(self, cards: Iterable[int]):
        """Use the given cards, dealing the first one first."""
        self._cards = list(cards)
        self._cards.reverse()

    @classmethod
    def shuffled(cls, rng: Random) -> "Deck":
        cards = list(range(DECK_SIZE))
        rng.shuffle(cards)
        return cls(cards)

    def draw(self) -> int:
        if not self._cards:
            raise IndexError("The deck is empty")
        return self._cards.pop()

    def __len__(self) -> int:
        return len(self._cards)
