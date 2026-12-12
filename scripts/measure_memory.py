"""Порівнює піковий обсяг пам'яті та час: список записів проти потокової обробки."""

import sys
import tempfile
import time
import tracemalloc
from collections.abc import Callable
from pathlib import Path

from kzp_lab06.analysis import make_summary, stream_summary
from kzp_lab06.loader import iter_records, load_records
from kzp_lab06.reporting import format_report

ROWS = 200_000
GENRES = ("Роман", "Поезія", "Повість", "Драма", "Фантастика")


def generate(path: Path, rows: int) -> None:
    """Записує великий CSV: рядок за рядком, без накопичення в пам'яті."""
    with path.open("w", encoding="utf-8", newline="\n") as target:
        target.write("title,author,year,pages,genre\n")
        for number in range(rows):
            year = 2000 + number % 30
            author = f"Автор {number % 500}"
            pages = 100 + number % 700
            target.write(f"Книга {number},{author},{year},{pages},{GENRES[number % 5]}\n")


def measure(label: str, action: Callable[[], str]) -> str:
    """Виконує дію, друкує піковий обсяг пам'яті (tracemalloc) і час; повертає звіт."""
    tracemalloc.start()
    started = time.perf_counter()
    report = action()
    elapsed = time.perf_counter() - started
    _, peak = tracemalloc.get_traced_memory()
    tracemalloc.stop()
    print(f"{label}: пік {peak / 1024 / 1024:.2f} МіБ, час {elapsed:.2f} с")
    return report


def main() -> int:
    """Генерує CSV, вимірює обидва режими й перевіряє, що звіти однакові."""
    with tempfile.TemporaryDirectory() as temporary:
        path = Path(temporary) / "large.csv"
        generate(path, ROWS)
        print(f"Рядків у CSV: {ROWS}")
        listed = measure("Список записів", lambda: format_report(make_summary(load_records(path))))
        streamed = measure(
            "Потоковий режим", lambda: format_report(stream_summary(iter_records(path)))
        )
    if listed != streamed:
        print("Звіти режимів відрізняються")
        return 1
    print("Звіти обох режимів однакові")
    return 0


if __name__ == "__main__":
    sys.exit(main())
