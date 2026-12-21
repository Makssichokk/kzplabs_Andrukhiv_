"""Формування та запис текстового звіту. CSV тут не читається."""

from pathlib import Path
from types import TracebackType
from typing import TextIO

from .models import BookSummary


def format_report(summary: BookSummary, reading: bool = False) -> str:
    """Форматує підсумок у детермінований звіт; reading додає розділ про час читання."""
    longest = "немає" if summary.longest is None else str(summary.longest)
    lines = [
        "Бібліотека: звіт",
        f"Відбір: книги, видані з {summary.minimum_year} року",
        f"Кількість книг: {summary.count}",
        f"Сумарна кількість сторінок: {summary.total_pages}",
        f"Найдовша книга: {longest}",
        "Кількість книг за жанрами:",
    ]
    lines.extend(f"  {genre}: {count}" for genre, count in summary.genres)
    lines.append(f"Автори ({len(summary.authors)}):")
    lines.extend(f"  {author}" for author in sorted(summary.authors))
    if reading:
        lines.append("Час читання, хв:")
        lines.extend(
            f"  {item.kind}: {item.minutes:.1f} хв (книг: {item.count})" for item in summary.kinds
        )
        lines.append(f"Усього: {summary.total_minutes:.1f} хв")
        if summary.top_author is None:
            lines.append("Топ автора: немає")
        else:
            lines.append(f"Топ автора: {summary.top_author} (книг: {summary.top_author_books})")
    return "\n".join(lines) + "\n"


class ReportWriter:
    """Контекстний менеджер запису звіту: спершу *.tmp, після успіху — заміна звіту.

    Якщо всередині блоку виник виняток, чернетка видаляється, попередній звіт
    лишається, а виняток не поглинається.
    """

    def __init__(self, path: Path) -> None:
        self.path = path
        self._temporary = path.with_name(path.name + ".tmp")
        self._file: TextIO | None = None

    @property
    def closed(self) -> bool:
        """True, коли файл чернетки не відкрито (ще не відкрито або вже закрито)."""
        return self._file is None or self._file.closed

    def __enter__(self) -> "ReportWriter":
        self.path.parent.mkdir(parents=True, exist_ok=True)
        self._file = self._temporary.open("w", encoding="utf-8", newline="\n")
        return self

    def write(self, text: str) -> None:
        """Записує текст у чернетку звіту."""
        if self._file is None or self._file.closed:
            raise ValueError("Файл звіту не відкрито")
        self._file.write(text)

    def __exit__(
        self,
        exc_type: type[BaseException] | None,
        exc: BaseException | None,
        traceback: TracebackType | None,
    ) -> bool:
        if self._file is not None:
            self._file.close()
        if exc_type is None:
            self._temporary.replace(self.path)
        else:
            self._temporary.unlink(missing_ok=True)
        return False


def write_report(path: Path, text: str) -> None:
    """Записує звіт у файл UTF-8 з переносами \\n через ReportWriter."""
    with ReportWriter(path) as writer:
        writer.write(text)
