"""Тести аналізу: відбір, множини, словники, час читання, протокол Readable."""

import dataclasses
from pathlib import Path

import pytest

from kzp_lab07 import analysis
from kzp_lab07.analysis import (
    author_ranking,
    by_reading_time,
    genre_counts,
    longest_book,
    make_summary,
    reading_by_kind,
    select_recent,
    unique_authors,
)
from kzp_lab07.models import AudioBook, PrintedBook


class Duck:
    """Не успадковує Book, але має всі члени Readable (качина типізація)."""

    kind = "качка"

    def __init__(self, title: str, author: str, year: int, pages: int, genre: str) -> None:
        self.title, self.author, self.year = title, author, year
        self.pages, self.genre = pages, genre

    def reading_time(self) -> float:
        return self.pages * 3.0


def sample() -> list:
    """Невеликий набір: 2019 відсіюється, 2020 лежить на межі."""
    return [
        PrintedBook("Стара", "Ан", 2019, 900, "Роман"),
        PrintedBook("Межа", "Ан", 2020, 100, "Роман"),
        AudioBook("Звук (audio)", "Бо", 2021, 100, "Поезія"),
        PrintedBook("Нова", "Бо", 2022, 200, "Поезія"),
        PrintedBook("Ще", "Ві", 2022, 50, "Драма"),
    ]


def test_select_recent_includes_boundary() -> None:
    """Межа року входить, старіші книги відсіюються."""
    titles = [book.title for book in select_recent(sample(), 2020)]
    assert titles == ["Межа", "Звук (audio)", "Нова", "Ще"]


def test_select_recent_default_year_and_empty() -> None:
    """Типовий поріг 2020; порожній вхід дає порожній список."""
    assert len(select_recent(sample())) == 4
    assert select_recent([]) == []


def test_unique_authors_is_set() -> None:
    """Автори унікальні, навіть коли в автора кілька книг."""
    assert unique_authors(sample()) == {"Ан", "Бо", "Ві"}


def test_genre_counts_sorted_and_counted() -> None:
    """Словник за жанрами впорядкований за ключами."""
    result = genre_counts(sample())
    assert list(result) == ["Драма", "Поезія", "Роман"]
    assert result == {"Драма": 1, "Поезія": 2, "Роман": 2}


def test_longest_book_and_tie_break() -> None:
    """Найдовша книга; за рівності сторінок обирається за назвою."""
    assert longest_book(sample()).title == "Стара"
    tied = [PrintedBook("Б", "x", 2020, 10, "g"), PrintedBook("А", "x", 2020, 10, "g")]
    assert longest_book(tied).title == "А"
    assert longest_book([]) is None


def test_by_reading_time_order() -> None:
    """Довший час читання першим: аудіо (200) перед друкованою (150)."""
    books = [PrintedBook("П", "a", 2020, 100, "g"), AudioBook("А (audio)", "a", 2020, 100, "g")]
    assert [b.kind for b in by_reading_time(books)] == ["аудіо", "друкована"]


def test_author_ranking_and_tie_break() -> None:
    """Кількість книг спадає, за рівності — алфавіт."""
    assert author_ranking(sample()) == [("Ан", 2), ("Бо", 2), ("Ві", 1)]
    assert author_ranking([]) == []


def test_reading_by_kind_uses_different_formulas() -> None:
    """Підтипи рахуються за різними формулами на однакових сторінках."""
    result = reading_by_kind(select_recent(sample(), 2020))
    assert [(r.kind, r.count, r.minutes) for r in result] == [
        ("аудіо", 1, 200.0),
        ("друкована", 3, 525.0),
    ]


def test_make_summary_values() -> None:
    """Підсумок містить кількість, сторінки, жанри, авторів, топ автора й час."""
    summary = make_summary(sample(), 2020)
    assert summary.count == 4
    assert summary.total_pages == 450
    assert summary.genres == (("Драма", 1), ("Поезія", 2), ("Роман", 1))
    assert summary.authors == frozenset({"Ан", "Бо", "Ві"})
    assert summary.longest.title == "Нова"
    assert (summary.top_author, summary.top_author_books) == ("Бо", 2)
    assert summary.total_minutes == 725.0


def test_make_summary_empty() -> None:
    """Порожній відбір не є помилкою: нулі й None."""
    summary = make_summary(sample(), 3000)
    assert (summary.count, summary.total_pages, summary.total_minutes) == (0, 0, 0.0)
    assert summary.longest is None and summary.top_author is None
    assert summary.genres == () and summary.kinds == ()


def test_summary_does_not_depend_on_order() -> None:
    """Перестановка записів не змінює підсумок."""
    books = sample()
    assert make_summary(books, 2020) == make_summary(list(reversed(books)), 2020)


def test_summary_is_frozen() -> None:
    """Підсумок незмінний."""
    with pytest.raises(dataclasses.FrozenInstanceError):
        make_summary(sample()).count = 0  # type: ignore[misc]


def test_input_is_not_modified() -> None:
    """Аналіз не змінює вхідний список."""
    books = sample()
    snapshot = list(books)
    make_summary(books)
    assert books == snapshot


def test_duck_works_in_all_functions() -> None:
    """Об'єкт без успадкування від Book працює в усіх функціях аналізу."""
    ducks = [Duck("Д1", "Ка", 2021, 10, "Ж"), Duck("Д2", "Ка", 2022, 20, "Ж")]
    assert len(select_recent(ducks, 2022)) == 1
    assert unique_authors(ducks) == {"Ка"}
    assert genre_counts(ducks) == {"Ж": 2}
    assert longest_book(ducks).title == "Д2"
    assert author_ranking(ducks) == [("Ка", 2)]
    assert by_reading_time(ducks)[0].title == "Д2"
    summary = make_summary(ducks, 2020)
    assert summary.total_minutes == 90.0
    assert [(k.kind, k.count) for k in summary.kinds] == [("качка", 2)]


def test_analysis_source_has_no_type_checks() -> None:
    """У analysis.py немає перевірок типу та назв підтипів."""
    source = Path(analysis.__file__).read_text(encoding="utf-8")
    for forbidden in ("isinstance", "PrintedBook", "AudioBook", "type("):
        assert forbidden not in source
