"""Командний рядок: аргументи, коди завершення та межа помилок."""

import argparse
import contextlib
import sys
from pathlib import Path

from .analysis import DEFAULT_MINIMUM_YEAR, make_summary
from .errors import DataError
from .loader import load_books
from .reporting import format_report, write_report

EXIT_OK = 0
EXIT_DATA_ERROR = 1
EXIT_FILE_ERROR = 3
EXIT_UNEXPECTED = 4


def build_parser() -> argparse.ArgumentParser:
    """Створює розбірник аргументів (помилка аргументів завершує програму з кодом 2)."""
    parser = argparse.ArgumentParser(
        prog="kzp-lab07", description="Звіт за CSV-каталогом книжок (варіант 1, об'єкти)."
    )
    parser.add_argument("input_csv", type=Path, help="вхідний CSV-файл")
    parser.add_argument("output_report", type=Path, help="вихідний текстовий звіт")
    parser.add_argument(
        "--minimum-year",
        "--min-year",
        dest="minimum_year",
        type=int,
        default=DEFAULT_MINIMUM_YEAR,
        help="найменший рік видання для відбору (типово 2020)",
    )
    parser.add_argument(
        "--reading",
        action="store_true",
        help="додати розділ про час читання й топ автора",
    )
    return parser


def _configure_streams() -> None:
    """Задає UTF-8 для stdout і stderr, бо консоль Windows може мати інше кодування."""
    for stream in (sys.stdout, sys.stderr):
        with contextlib.suppress(AttributeError, ValueError):
            stream.reconfigure(encoding="utf-8")


def main(argv: list[str] | None = None) -> int:
    """Читає CSV, будує звіт і записує його; повертає код завершення (0, 1, 3 або 4)."""
    _configure_streams()
    parser = build_parser()
    args = parser.parse_args(argv)
    if args.input_csv.resolve() == args.output_report.resolve():
        parser.error("вхідний і вихідний файли збігаються")
    try:
        summary = make_summary(load_books(args.input_csv), args.minimum_year)
        write_report(args.output_report, format_report(summary, reading=args.reading))
    except DataError as error:
        print(f"Помилка даних: {error}", file=sys.stderr)
        if error.__cause__ is not None:
            print(f"Причина: {error.__cause__}", file=sys.stderr)
        return EXIT_DATA_ERROR
    except OSError as error:
        print(f"Помилка файла: {error}", file=sys.stderr)
        return EXIT_FILE_ERROR
    except Exception as error:  # межа CLI: помилка не маскується, а стає кодом 4
        print(f"Неочікувана помилка: {error}", file=sys.stderr)
        return EXIT_UNEXPECTED
    print(f"Звіт записано: {args.output_report}")
    return EXIT_OK


if __name__ == "__main__":
    raise SystemExit(main())
