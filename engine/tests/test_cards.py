from random import Random

import pytest

from shahspoker.cards import (
    Deck,
    card_to_string,
    make_card,
    parse_card,
    rank_of,
    suit_of,
)


def deal_all(deck):
    return [deck.draw() for _ in range(len(deck))]


@pytest.mark.parametrize(
    "text, card", [("2c", 0), ("2s", 3), ("3c", 4), ("Tc", 32), ("Ah", 50), ("As", 51)]
)
def test_known_cards(text, card):
    assert parse_card(text) == card
    assert card_to_string(card) == text


def test_every_card_survives_a_round_trip():
    for card in range(52):
        assert parse_card(card_to_string(card)) == card
        assert make_card(rank_of(card), suit_of(card)) == card


def test_card_strings_are_all_different():
    assert len({card_to_string(card) for card in range(52)}) == 52


@pytest.mark.parametrize("text", ["", "A", "Zx", "1c", "0c", "Ahx", "10h", "ah", "AH", "hA"])
def test_invalid_strings_are_rejected(text):
    with pytest.raises(ValueError):
        parse_card(text)


@pytest.mark.parametrize("rank, suit", [(13, 0), (-1, 0), (0, 4), (0, -1)])
def test_invalid_ranks_and_suits_are_rejected(rank, suit):
    with pytest.raises(ValueError):
        make_card(rank, suit)


@pytest.mark.parametrize("card", [-1, 52])
def test_invalid_cards_have_no_string(card):
    with pytest.raises(ValueError):
        card_to_string(card)


def test_shuffled_deck_has_every_card_once():
    cards = deal_all(Deck.shuffled(Random(1)))
    assert cards != list(range(52))
    assert sorted(cards) == list(range(52))


def test_same_seed_deals_the_same_cards():
    first = deal_all(Deck.shuffled(Random(7)))
    assert deal_all(Deck.shuffled(Random(7))) == first
    assert deal_all(Deck.shuffled(Random(8))) != first


def test_preset_deck_deals_in_order_without_changing_the_list():
    cards = [5, 40, 12]
    assert deal_all(Deck(cards)) == [5, 40, 12]
    assert cards == [5, 40, 12]


def test_drawing_from_an_empty_deck_fails():
    with pytest.raises(IndexError):
        Deck([]).draw()
