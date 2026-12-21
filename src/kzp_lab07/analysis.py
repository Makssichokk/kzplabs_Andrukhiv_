"""Обчислення над книгами. Працює лише через Readable: типи підтипів тут невідомі."""

from collections.abc import Iterable, Sequence
from typing import Any

from .models import BookSummary, KindTime, Readable

DEFAULT_MINIMUM_YEAR = 2020


def select_recent(
    books: Sequence[Readable], minimum_year: int = DEFAULT_MINIMUM_YEAR
) -> list[Readable]:
    """Відбирає книги, видані не раніше minimum_year (межа входить)."""
    return [book for book in books if book.year >= minimum_year]


def unique_authors(books: Iterable[Readable]) -> set[str]:
    """Повертає множину унікальних авторів."""
    return {book.author for book in books}


def genre_counts(books: Iterable[Readable]) -> dict[str, int]:
    """Рахує книги за жанрами; ключі впорядковано, тож звіт не залежить від порядку рядків."""
    items = list(books)
    genres = {book.genre for book in items}
    return {genre: sum(1 for book in items if book.genre == genre) for genre in sorted(genres)}


def longest_key(book: Readable) -> tuple[Any, ...]:
    """Ключ найдовшої книги: більше сторінок, за рівності — назва, автор, рік, жанр."""
    return (-book.pages, book.title, book.author, book.year, book.genre)


def reading_key(book: Readable) -> tuple[Any, ...]:
    """Ключ порядку за часом: довший час читання першим, далі назва й автор."""
    return (-book.reading_time(), book.title, book.author)


def longest_book(books: Iterable[Readable]) -> Readable | None:
    """Повертає найдовшу книгу або None для порожнього набору."""
    return min(books, key=longest_key, default=None)


def by_reading_time(books: Iterable[Readable]) -> list[Readable]:
    """Книги від найдовшого часу читання до найкоротшого."""
    return sorted(books, key=reading_key)


def author_ranking(books: Iterable[Readable]) -> list[tuple[str, int]]:
    """Автори за кількістю книг (спадання), за рівності — за алфавітом."""
    items = list(books)
    authors = {book.author for book in items}
    counts = {author: sum(1 for book in items if book.author == author) for author in authors}
    return sorted(counts.items(), key=lambda pair: (-pair[1], pair[0]))


def reading_by_kind(books: Iterable[Readable]) -> tuple[KindTime, ...]:
    """Кількість книг і сумарний час за видом, упорядковано за назвою виду."""
    items = list(books)
    kinds = sorted({book.kind for book in items})
    return tuple(
        KindTime(
            kind,
            sum(1 for book in items if book.kind == kind),
            sum(book.reading_time() for book in items if book.kind == kind),
        )
        for kind in kinds
    )


def make_summary(
    books: Sequence[Readable], minimum_year: int = DEFAULT_MINIMUM_YEAR
) -> BookSummary:
    """Будує незмінний підсумок за відібраними книгами."""
    selected = select_recent(books, minimum_year)
    ranking = author_ranking(selected)
    kinds = reading_by_kind(selected)
    return BookSummary(
        minimum_year=minimum_year,
        count=len(selected),
        total_pages=sum(book.pages for book in selected),
        genres=tuple(genre_counts(selected).items()),
        authors=frozenset(unique_authors(selected)),
        longest=longest_book(selected),
        top_author=ranking[0][0] if ranking else None,
        top_author_books=ranking[0][1] if ranking else 0,
        total_minutes=sum(item.minutes for item in kinds),
        kinds=kinds,
    )
