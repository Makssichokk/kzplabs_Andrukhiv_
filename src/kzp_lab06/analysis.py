"""Обчислення над записами: відбір, множина, словник, підсумки. Файли тут не відкриваються."""

from collections.abc import Iterable
from typing import Any

from .loader import Record

DEFAULT_MINIMUM_YEAR = 2020
NUMERIC_FIELDS = ("year", "pages")


def select_recent(
    records: Iterable[Record], minimum_year: int = DEFAULT_MINIMUM_YEAR
) -> list[Record]:
    """Відбирає книги, видані не раніше minimum_year (межа входить)."""
    return [record for record in records if record["year"] >= minimum_year]


def unique_authors(records: Iterable[Record]) -> set[str]:
    """Повертає множину унікальних авторів."""
    return {str(record["author"]) for record in records}


def genre_counts(records: Iterable[Record]) -> dict[str, int]:
    """Рахує книги за жанрами; ключі впорядковано, тож звіт не залежить від порядку рядків."""
    items = list(records)
    genres = {str(record["genre"]) for record in items}
    return {
        genre: sum(1 for record in items if record["genre"] == genre)
        for genre in sorted(genres)
    }


def _longest_key(record: Record) -> tuple[Any, ...]:
    """Ключ порівняння: найбільше сторінок, за рівності — назва, автор, рік, жанр."""
    return (-record["pages"], record["title"], record["author"], record["year"], record["genre"])


def longest_book(records: Iterable[Record]) -> Record | None:
    """Повертає найдовшу книгу або None для порожнього набору."""
    return min(records, key=_longest_key, default=None)


def summarize(
    records: Iterable[Record],
    *metrics: str,
    minimum_year: int = DEFAULT_MINIMUM_YEAR,
    **labels: str,
) -> dict[str, Any]:
    """Обчислює суми вибраних числових полів для книг, виданих не раніше minimum_year.

    metrics — назви числових полів (year, pages); labels — підписи для ключів результату.
    Невідома метрика дає ValueError, порожній після відбору набір дає суму 0.0.
    """
    unknown = [metric for metric in metrics if metric not in NUMERIC_FIELDS]
    if unknown:
        raise ValueError(f"Невідома метрика: {', '.join(unknown)}")
    selected = select_recent(records, minimum_year)
    result: dict[str, Any] = {"count": len(selected)}
    for metric in metrics:
        result[labels.get(metric, metric)] = float(sum(record[metric] for record in selected))
    return result


def make_summary(
    records: Iterable[Record], minimum_year: int = DEFAULT_MINIMUM_YEAR
) -> dict[str, Any]:
    """Будує підсумок за списком записів: кількість, сторінки, найдовша книга, жанри, автори."""
    items = list(records)
    selected = select_recent(items, minimum_year)
    totals = summarize(items, "pages", minimum_year=minimum_year, pages="total_pages")
    return {
        "minimum_year": minimum_year,
        "count": totals["count"],
        "total_pages": int(totals["total_pages"]),
        "longest": longest_book(selected),
        "genre_counts": genre_counts(selected),
        "authors": unique_authors(selected),
    }


def stream_summary(
    records: Iterable[Record], minimum_year: int = DEFAULT_MINIMUM_YEAR
) -> dict[str, Any]:
    """Той самий підсумок, що й make_summary, за один прохід без збереження записів."""
    count = 0
    total_pages = 0
    longest: Record | None = None
    genres: dict[str, int] = {}
    authors: set[str] = set()
    for record in records:
        if record["year"] < minimum_year:
            continue
        count += 1
        total_pages += record["pages"]
        authors.add(record["author"])
        genres[record["genre"]] = genres.get(record["genre"], 0) + 1
        if longest is None or _longest_key(record) < _longest_key(longest):
            longest = record
    return {
        "minimum_year": minimum_year,
        "count": count,
        "total_pages": total_pages,
        "longest": longest,
        "genre_counts": dict(sorted(genres.items())),
        "authors": authors,
    }
