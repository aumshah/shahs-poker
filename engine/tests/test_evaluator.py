from collections import Counter
from itertools import combinations
from random import Random

import pytest

from shahspoker.cards import parse_card
from shahspoker.evaluator import Category, evaluate


def score(text):
    return evaluate([parse_card(word) for word in text.split()])


@pytest.mark.parametrize(
    "hand, category",
    [
        ("Ah Kd 9s 5c 2h", Category.HIGH_CARD),
        ("Ah Ad 9s 5c 2h", Category.ONE_PAIR),
        ("Ah Ad 9s 9c 2h", Category.TWO_PAIR),
        ("Ah Ad As 9c 2h", Category.THREE_OF_A_KIND),
        ("9h 8d 7s 6c 5h", Category.STRAIGHT),
        ("Ah Kd Qs Jc Th", Category.STRAIGHT),
        ("Ah 2d 3s 4c 5h", Category.STRAIGHT),
        ("Ah Jh 9h 5h 2h", Category.FLUSH),
        ("Ah Ad As 9c 9h", Category.FULL_HOUSE),
        ("Ah Ad As Ac 9h", Category.FOUR_OF_A_KIND),
        ("9h 8h 7h 6h 5h", Category.STRAIGHT_FLUSH),
        ("Ah 2h 3h 4h 5h", Category.STRAIGHT_FLUSH),
        # Not straights: they wrap around the ace.
        ("Qh Kd As 2c 3h", Category.HIGH_CARD),
        ("Kh Ad 2s 3c 4h", Category.HIGH_CARD),
    ],
)
def test_five_card_categories(hand, category):
    assert score(hand)[0] == category


@pytest.mark.parametrize(
    "better, worse",
    [
        ("Ah Kd 9s 5c 3h", "As Kc 9d 5h 2s"),  # last kicker
        ("3h 3d 4s 5c 7h", "2s 2c Ad Kh Qs"),  # pair before kickers
        ("Ah Ad Ks 5c 2h", "As Ac Qd Jh Ts"),  # pair kicker
        ("Ah Ad 3s 3c 2h", "Ks Kc Qd Qh Js"),  # top pair first
        ("Ah Ad 9s 9c 2h", "As Ac 8d 8h Ks"),  # then second pair
        ("Ah Ad 9s 9c 3h", "As Ac 9d 9h 2s"),  # then kicker
        ("3h 3d 3s 2c 2h", "2s 2d 2c Ad Ah"),  # full house: trips first
        ("6h 5d 4s 3c 2h", "As 2c 3d 4h 5s"),  # the ace is low in A-5
        ("6h 5h 4h 3h 2h", "As 2s 3s 4s 5s"),
        ("Ah Jh 9h 5h 3h", "As Js 9s 5s 2s"),  # flush kicker
    ],
)
def test_tie_breaks(better, worse):
    assert score(better) > score(worse)


@pytest.mark.parametrize(
    "first, second",
    [
        ("Ah Kh Qh Jh 9h", "As Ks Qs Js 9s"),  # suits never break ties
        ("Ah Kh Qd Jd Ts 2c 3c", "Ah Kh Qd Jd Ts 9s 9d"),  # the board plays
        ("Ah Ad Kd Qs Js 3c 2c", "Ah Ad Kd Qs Js 5c 4c"),  # unused cards don't count
    ],
)
def test_exact_ties(first, second):
    assert score(first) == score(second)


@pytest.mark.parametrize("hand", ["", "Ah Kd 9s 5c", "Ah Kd 9s 5c 2h 3h 4h 6h"])
def test_wrong_number_of_cards_is_rejected(hand):
    with pytest.raises(ValueError):
        score(hand)


def test_card_order_does_not_matter_and_input_is_unchanged():
    rng = Random(1)
    for _ in range(500):
        cards = rng.sample(range(52), 7)
        original = list(cards)
        expected = evaluate(cards)
        assert cards == original
        rng.shuffle(cards)
        assert evaluate(cards) == expected


@pytest.mark.parametrize("size", [6, 7])
def test_matches_the_best_five_card_hand(size):
    """Brute force: a larger hand is worth exactly its best five-card combination."""
    rng = Random(size)
    for _ in range(3000):
        cards = rng.sample(range(52), size)
        # Half the hands use few suits or few ranks, so that rare hands come up often.
        if rng.random() < 0.25:
            cards = rng.sample([c for c in range(52) if c % 4 < 2], size)
        elif rng.random() < 0.33:
            low = rng.randrange(10)
            cards = rng.sample(range(4 * low, 4 * low + 16), size)
        best = max(evaluate(five) for five in combinations(cards, 5))
        assert evaluate(cards) == best, cards


@pytest.mark.slow
def test_category_counts_over_every_five_card_hand():
    """The number of five-card hands in each category is known exactly."""
    counts = Counter(evaluate(hand)[0] for hand in combinations(range(52), 5))
    assert counts == {
        Category.HIGH_CARD: 1_302_540,
        Category.ONE_PAIR: 1_098_240,
        Category.TWO_PAIR: 123_552,
        Category.THREE_OF_A_KIND: 54_912,
        Category.STRAIGHT: 10_200,
        Category.FLUSH: 5_108,
        Category.FULL_HOUSE: 3_744,
        Category.FOUR_OF_A_KIND: 624,
        Category.STRAIGHT_FLUSH: 40,
    }
