"""Порівнює піковий обсяг пам'яті та час створення: словники проти об'єктів."""

import csv
import sys
import tempfile
import time
import tracemalloc
from collections.abc import Callable
from pathlib import Path
from typing import Any

from kzp_lab07.loader import load_books

ROWS = 100_000
GENRES = ("Роман", "Поезія", "Повість", "Драма", "Фантастика")


def generate(path: Path, rows: int) -> None:
    """Записує великий CSV: рядок за рядком, без накопичення в пам'яті."""
    with path.open("w", encoding="utf-8", newline="\n") as target:
        target.write("title,author,year,pages,genre\n")
        for number in range(rows):
            title = f"Книга {number}" + (" (audio)" if number % 4 == 0 else "")
            year = 2000 + number % 30
            target.write(f"{title},Автор {number % 500},{year},{100 + number % 700},")
            target.write(f"{GENRES[number % 5]}\n")


def load_dicts(path: Path) -> list[dict[str, Any]]:
    """Модель лабораторної №6: словники без перевірок у setter-ах."""
    with path.open("r", encoding="utf-8", newline="") as source:
        return [
            {**row, "year": int(row["year"]), "pages": int(row["pages"])}
            for row in csv.DictReader(source)
        ]


def measure(label: str, action: Callable[[], int]) -> int:
    """Виконує дію, друкує піковий обсяг пам'яті (tracemalloc) і час; повертає суму сторінок."""
    tracemalloc.start()
    started = time.perf_counter()
    total_pages = action()
    elapsed = time.perf_counter() - started
    _, peak = tracemalloc.get_traced_memory()
    tracemalloc.stop()
    print(f"{label}: пік {peak / 1024 / 1024:.2f} МіБ, час створення {elapsed:.2f} с")
    return total_pages


def main() -> int:
    """Генерує CSV, вимірює обидві моделі й перевіряє, що суми сторінок однакові."""
    with tempfile.TemporaryDirectory() as temporary:
        path = Path(temporary) / "large.csv"
        generate(path, ROWS)
        print(f"Рядків у CSV: {ROWS}")
        dicts = measure("Словники", lambda: sum(item["pages"] for item in load_dicts(path)))
        objects = measure("Об'єкти", lambda: sum(book.pages for book in load_books(path)))
    if dicts != objects:
        print("Суми сторінок відрізняються")
        return 1
    print("Суми сторінок обох моделей однакові")
    return 0


if __name__ == "__main__":
    sys.exit(main())
