"""Тести функцій аналізу."""

from pathlib import Path

import pytest

from kzp_lab06.analysis import (
    genre_counts,
    longest_book,
    make_summary,
    select_recent,
    stream_summary,
    summarize,
    unique_authors,
)
from kzp_lab06.loader import iter_records, load_records

ROOT = Path(__file__).resolve().parents[1]


def book(title: str, author: str, year: int, pages: int, genre: str) -> dict[str, object]:
    """Створює запис для тестів."""
    return {"title": title, "author": author, "year": year, "pages": pages, "genre": genre}


SAMPLE = [
    book("A", "Ann", 2022, 100, "novel"),
    book("B", "Bob", 2019, 500, "poetry"),
    book("C", "Ann", 2020, 300, "novel"),
    book("D", "Cid", 2021, 300, "science"),
]


def test_select_recent_includes_boundary_year() -> None:
    """Межа відбору входить, а старіші книги відсіюються."""
    titles = [record["title"] for record in select_recent(SAMPLE)]
    assert titles == ["A", "C", "D"]


def test_select_recent_with_custom_year() -> None:
    """Поріг року можна змінити."""
    assert [record["title"] for record in select_recent(SAMPLE, 2021)] == ["A", "D"]


def test_select_recent_on_empty_input() -> None:
    """Порожній вхід дає порожній відбір."""
    assert select_recent([]) == []


def test_select_recent_can_be_empty() -> None:
    """Відбір може бути порожнім, коли жодна книга не проходить умову."""
    assert select_recent(SAMPLE, 3000) == []


def test_unique_authors_removes_duplicates() -> None:
    """Множина авторів не містить дублікатів."""
    assert unique_authors(SAMPLE) == {"Ann", "Bob", "Cid"}


def test_unique_authors_on_empty_input() -> None:
    """Для порожнього входу множина порожня."""
    assert unique_authors([]) == set()


def test_genre_counts_are_sorted_and_correct() -> None:
    """Кількість за жанрами має стабільний порядок ключів."""
    counts = genre_counts(SAMPLE)
    assert counts == {"novel": 2, "poetry": 1, "science": 1}
    assert list(counts) == ["novel", "poetry", "science"]


def test_genre_counts_on_empty_input() -> None:
    """Порожній вхід дає порожній словник."""
    assert genre_counts([]) == {}


def test_longest_book_picks_most_pages() -> None:
    """Найдовша книга має найбільше сторінок."""
    assert longest_book(SAMPLE)["title"] == "B"


def test_longest_book_tie_is_resolved_by_title() -> None:
    """За рівної кількості сторінок вибір однозначний: першою за назвою."""
    tied = [book("Б", "x", 2020, 10, "g"), book("А", "x", 2020, 10, "g")]
    assert longest_book(tied)["title"] == "А"
    assert longest_book(list(reversed(tied)))["title"] == "А"


def test_longest_book_on_empty_input() -> None:
    """Для порожнього набору найдовшої книги немає."""
    assert longest_book([]) is None


def test_summarize_with_args_default_and_kwargs() -> None:
    """Позиційні метрики, типовий параметр і підписи працюють разом."""
    result = summarize(SAMPLE, "pages", "year", minimum_year=2021, pages="Сторінки", year="Роки")
    assert result == {"count": 2, "Сторінки": 400.0, "Роки": 4043.0}


def test_summarize_uses_default_minimum_year() -> None:
    """Без minimum_year застосовується типове значення 2020."""
    assert summarize(SAMPLE)["count"] == 3
    assert summarize(SAMPLE, "pages")["pages"] == 700.0


def test_summarize_default_has_no_state_between_calls() -> None:
    """Повторні виклики з типовим значенням дають однаковий результат."""
    assert summarize(SAMPLE, "pages") == summarize(SAMPLE, "pages")


def test_summarize_empty_selection_gives_zero_sums() -> None:
    """Порожній після відбору набір дає суму 0.0, а не помилку."""
    result = summarize(SAMPLE, "pages", minimum_year=3000)
    assert result == {"count": 0, "pages": 0.0}
    assert isinstance(result["pages"], float)


def test_summarize_unknown_metric_is_rejected() -> None:
    """Невідома метрика відхиляється явною ValueError, навіть для порожнього набору."""
    with pytest.raises(ValueError, match="Невідома метрика: price"):
        summarize(SAMPLE, "price")
    with pytest.raises(ValueError, match="Невідома метрика"):
        summarize([], "price")


def test_make_summary_values() -> None:
    """Підсумок містить кількість, сторінки, найдовшу книгу, жанри й авторів."""
    summary = make_summary(SAMPLE)
    assert summary["count"] == 3
    assert summary["total_pages"] == 700
    assert summary["longest"]["title"] == "C"
    assert summary["genre_counts"] == {"novel": 2, "science": 1}
    assert summary["authors"] == {"Ann", "Cid"}


def test_make_summary_does_not_depend_on_row_order() -> None:
    """Перестановка записів не змінює підсумок."""
    assert make_summary(list(reversed(SAMPLE))) == make_summary(SAMPLE)


def test_make_summary_on_empty_input() -> None:
    """Порожній вхід дає нульовий підсумок без помилок."""
    summary = make_summary([])
    assert summary["count"] == 0
    assert summary["total_pages"] == 0
    assert summary["longest"] is None
    assert summary["genre_counts"] == {}
    assert summary["authors"] == set()


def test_make_summary_keeps_duplicates_as_separate_books() -> None:
    """Дублікати рахуються окремо, а множина авторів лишається унікальною."""
    duplicated = [book("A", "Ann", 2020, 10, "g"), book("A", "Ann", 2020, 10, "g")]
    summary = make_summary(duplicated)
    assert summary["count"] == 2
    assert summary["total_pages"] == 20
    assert summary["authors"] == {"Ann"}


def test_stream_summary_equals_list_summary_on_sample() -> None:
    """Потоковий підсумок на контрольному файлі дорівнює списковому."""
    path = ROOT / "data" / "input.csv"
    assert stream_summary(iter_records(path)) == make_summary(load_records(path))


def test_stream_summary_accepts_generator_and_custom_year() -> None:
    """Потоковий підсумок працює з генератором і приймає поріг року."""
    summary = stream_summary((record for record in SAMPLE), 2021)
    assert summary == make_summary(SAMPLE, 2021)


def test_stream_summary_on_empty_input() -> None:
    """Порожній потік дає той самий нульовий підсумок."""
    assert stream_summary(iter([])) == make_summary([])
