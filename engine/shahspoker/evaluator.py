"""Ranks poker hands of five to seven cards."""

from collections.abc import Sequence
from enum import IntEnum

Score = tuple[int, ...]


class Category(IntEnum):
    HIGH_CARD = 0
    ONE_PAIR = 1
    TWO_PAIR = 2
    THREE_OF_A_KIND = 3
    STRAIGHT = 4
    FLUSH = 5
    FULL_HOUSE = 6
    FOUR_OF_A_KIND = 7
    STRAIGHT_FLUSH = 8


def evaluate(cards: Sequence[int]) -> Score:
    """Score the best five-card hand that can be made from five to seven cards.

    The score is the category followed by the ranks that break ties, most important first.
    A higher score is a better hand, and equal scores are an exact tie. Raises ValueError
    for any other number of cards.
    """
    raise NotImplementedError