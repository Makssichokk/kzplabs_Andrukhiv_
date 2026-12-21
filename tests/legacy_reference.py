"""Еталонні обчислення на словниках (логіка лабораторної №6) для перевірки сумісності."""

import csv
from pathlib import Path
from typing import Any


def read_dicts(path: Path) -> list[dict[str, Any]]:
    """Читає CSV у словники з цілими year і pages."""
    with path.open("r", encoding="utf-8", newline="") as source:
        return [
            {
                "title": " ".join(row["title"].split()),
                "author": " ".join(row["author"].split()),
                "year": int(row["year"]),
                "pages": int(row["pages"]),
                "genre": " ".join(row["genre"].split()),
            }
            for row in csv.DictReader(source)
        ]


def legacy_report(records: list[dict[str, Any]], minimum_year: int) -> str:
    """Звіт лабораторної №6 за словниковою моделлю."""
    selected = [record for record in records if record["year"] >= minimum_year]
    authors = {record["author"] for record in selected}
    genres = {record["genre"] for record in selected}
    counts = {g: sum(1 for r in selected if r["genre"] == g) for g in sorted(genres)}
    longest = min(
        selected,
        key=lambda r: (-r["pages"], r["title"], r["author"], r["year"], r["genre"]),
        default=None,
    )
    if longest is None:
        line = "Найдовша книга: немає"
    else:
        line = (
            f"Найдовша книга: {longest['title']} ({longest['author']}, {longest['year']}), "
            f"{longest['pages']} стор."
        )
    lines = [
        "Бібліотека: звіт",
        f"Відбір: книги, видані з {minimum_year} року",
        f"Кількість книг: {len(selected)}",
        f"Сумарна кількість сторінок: {sum(r['pages'] for r in selected)}",
        line,
        "Кількість книг за жанрами:",
    ]
    lines.extend(f"  {genre}: {count}" for genre, count in counts.items())
    lines.append(f"Автори ({len(authors)}):")
    lines.extend(f"  {author}" for author in sorted(authors))
    return "\n".join(lines) + "\n"
