"""Читання CSV і перетворення рядків на об'єкти PrintedBook та AudioBook."""

import csv
import re
from collections.abc import Iterator
from pathlib import Path
from typing import Any

from .errors import DataError, FieldError
from .models import AudioBook, Book, PrintedBook

REQUIRED_FIELDS = ("title", "author", "year", "pages", "genre")
INTEGER_FIELDS = ("year", "pages")
AUDIO_MARK = "(audio)"
_INTEGER = re.compile(r"[+-]?\d+", re.ASCII)


def choose_class(title: str) -> type[Book]:
    """Обирає підтип: назва із суфіксом (audio) в кінці (без урахування регістру) — аудіокнига."""
    if " ".join(title.split()).lower().endswith(AUDIO_MARK):
        return AudioBook
    return PrintedBook


def _text_value(row: dict[Any, Any], field: str, row_number: int) -> str:
    value = row.get(field)
    text = " ".join(value.split()) if isinstance(value, str) else ""
    if not text:
        raise DataError(f"Рядок {row_number}: поле {field} порожнє", row_number, field)
    return text


def _integer_value(row: dict[Any, Any], field: str, row_number: int) -> int:
    value = row.get(field)
    text = value.strip() if isinstance(value, str) else ""
    if not text:
        raise DataError(f"Рядок {row_number}: поле {field} порожнє", row_number, field)
    try:
        # int() приймає "1_000", тому запис числа спершу перевіряється регулярним виразом.
        if not _INTEGER.fullmatch(text):
            raise ValueError(f"хибний запис числа: {text!r}")
        return int(text)
    except ValueError as error:
        message = f"Рядок {row_number}: поле {field} має бути цілим числом"
        raise DataError(message, row_number, field) from error


def build_book(row: dict[Any, Any], row_number: int) -> Book:
    """Перетворює рядок DictReader на об'єкт; перевірки значень виконують setter-и моделі."""
    if None in row:
        # DictReader збирає зайві значення під ключем None.
        raise DataError(f"Рядок {row_number}: забагато полів", row_number)
    values: dict[str, Any] = {}
    for field in REQUIRED_FIELDS:
        if field in INTEGER_FIELDS:
            values[field] = _integer_value(row, field, row_number)
        else:
            values[field] = _text_value(row, field, row_number)
    book_class = choose_class(values["title"])
    try:
        return book_class(**values)
    except FieldError as error:
        message = f"Рядок {row_number}: {error}"
        raise DataError(message, row_number, error.field) from error


def iter_lines(path: Path) -> Iterator[tuple[int, dict[Any, Any]]]:
    """Лінивo віддає пари (номер фізичного рядка, рядок DictReader); заголовок має номер 1."""
    try:
        with path.open("r", encoding="utf-8", newline="") as source:
            reader = csv.DictReader(source)
            header = reader.fieldnames
            if not header:
                raise DataError("Порожній CSV: немає заголовка")
            # Позначка порядку байтів (BOM) не повинна потрапляти в назву першого стовпця.
            reader.fieldnames = [name.lstrip("\ufeff") for name in header]
            missing = [field for field in REQUIRED_FIELDS if field not in reader.fieldnames]
            if missing:
                raise DataError("Відсутні стовпці: " + ", ".join(missing))
            for row in reader:
                yield reader.line_num, row
    except UnicodeDecodeError as error:
        raise DataError("Файл не є коректним UTF-8") from error


def iter_books(path: Path) -> Iterator[Book]:
    """Читає CSV по одному запису й віддає готові об'єкти."""
    for row_number, row in iter_lines(path):
        yield build_book(row, row_number)


def load_books(path: Path) -> list[Book]:
    """Читає весь CSV-файл у список об'єктів."""
    return list(iter_books(path))
