"""Формування та запис текстового звіту. CSV тут не читається."""

from pathlib import Path
from typing import Any


def _longest_line(longest: dict[str, Any] | None) -> str:
    """Формує рядок про найдовшу книгу."""
    if longest is None:
        return "Найдовша книга: немає"
    return (
        f"Найдовша книга: {longest['title']} ({longest['author']}, {longest['year']}), "
        f"{longest['pages']} стор."
    )


def format_report(summary: dict[str, Any]) -> str:
    """Форматує підсумок у детермінований текстовий звіт (ключі й автори відсортовано)."""
    lines = [
        "Бібліотека: звіт",
        f"Відбір: книги, видані з {summary['minimum_year']} року",
        f"Кількість книг: {summary['count']}",
        f"Сумарна кількість сторінок: {summary['total_pages']}",
        _longest_line(summary["longest"]),
        "Кількість книг за жанрами:",
    ]
    lines.extend(f"  {genre}: {count}" for genre, count in sorted(summary["genre_counts"].items()))
    lines.append(f"Автори ({len(summary['authors'])}):")
    lines.extend(f"  {author}" for author in sorted(summary["authors"]))
    return "\n".join(lines) + "\n"


def write_report(path: Path, text: str) -> None:
    """Створює каталог і записує звіт у файл UTF-8 з переносами рядків \\n."""
    path.parent.mkdir(parents=True, exist_ok=True)
    # with гарантує закриття файла навіть у разі помилки запису.
    with path.open("w", encoding="utf-8", newline="\n") as target:
        target.write(text)
