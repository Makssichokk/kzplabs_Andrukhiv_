"""Читання CSV та перетворення рядків на типізовані записи."""

import csv
import re
from collections.abc import Iterator
from itertools import islice
from pathlib import Path
from typing import Any

from .errors import DataError

Record = dict[str, Any]

REQUIRED_FIELDS = ("title", "author", "year", "pages", "genre")
INTEGER_FIELDS = ("year", "pages")
_INTEGER = re.compile(r"[+-]?\d+", re.ASCII)


def _text_field(row: dict[Any, Any], field: str, row_number: int) -> str:
    """Повертає текстове поле без зайвих пробілів; порожнє значення вважається помилкою."""
    value = row.get(field)
    text = " ".join(value.split()) if isinstance(value, str) else ""
    if not text:
        raise DataError(f"Рядок {row_number}: поле {field} порожнє")
    return text


def _integer_field(row: dict[Any, Any], field: str, row_number: int) -> int:
    """Перетворює поле на ціле число не менше 0 та додає номер рядка до помилки."""
    value = row.get(field)
    text = value.strip() if isinstance(value, str) else ""
    if not text:
        raise DataError(f"Рядок {row_number}: поле {field} порожнє")
    try:
        # int() приймає "1_000", тому запис числа спершу перевіряється регулярним виразом.
        if not _INTEGER.fullmatch(text):
            raise ValueError(f"хибний запис числа: {text!r}")
        number = int(text)
    except ValueError as error:
        raise DataError(f"Рядок {row_number}: поле {field} має бути цілим числом") from error
    if number < 0:
        raise DataError(f"Рядок {row_number}: поле {field} має бути не менше 0")
    return number


def _convert(row: dict[Any, Any], field: str, row_number: int) -> str | int:
    """Перетворює одне поле відповідно до його типу."""
    if field in INTEGER_FIELDS:
        return _integer_field(row, field, row_number)
    return _text_field(row, field, row_number)


def parse_row(row: dict[Any, Any], row_number: int) -> Record:
    """Перетворює рядок DictReader на запис; row_number потрапляє в текст помилки."""
    if None in row:
        # DictReader збирає зайві значення під ключем None.
        raise DataError(f"Рядок {row_number}: забагато полів")
    return {field: _convert(row, field, row_number) for field in REQUIRED_FIELDS}


def iter_records(path: Path) -> Iterator[Record]:
    """Лінивo читає CSV: по одному записі за раз, без збереження всього файла в пам'яті."""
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
                # line_num — фізичний рядок кінця запису; заголовок має номер 1.
                yield parse_row(row, reader.line_num)
    except UnicodeDecodeError as error:
        raise DataError("Файл не є коректним UTF-8") from error


def load_records(path: Path) -> list[Record]:
    """Читає весь CSV-файл у список записів."""
    return list(iter_records(path))


def preview(path: Path, count: int) -> list[Record]:
    """Повертає перші count записів, не читаючи решту файла."""
    records = iter_records(path)
    try:
        return list(islice(records, count))
    finally:
        records.close()
