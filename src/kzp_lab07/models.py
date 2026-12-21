"""Модель книг: базовий клас із перевірками, підтипи, протокол і незмінні підсумки.

Файли тут не читаються: модуль описує лише об'єкти та їхню поведінку.
"""

from abc import ABC, abstractmethod
from dataclasses import dataclass
from typing import Protocol

from .errors import FieldError

PRINTED_MINUTES_PER_PAGE = 1.5
AUDIO_MINUTES_PER_PAGE = 2.0


class Readable(Protocol):
    """Спільний інтерфейс книги: аналіз залежить лише від нього, а не від класів."""

    @property
    def title(self) -> str: ...

    @property
    def author(self) -> str: ...

    @property
    def year(self) -> int: ...

    @property
    def pages(self) -> int: ...

    @property
    def genre(self) -> str: ...

    @property
    def kind(self) -> str: ...

    def reading_time(self) -> float: ...


def _clean_text(field: str, value: object) -> str:
    """Прибирає зайві пробіли; не рядок або порожній рядок дає FieldError."""
    if not isinstance(value, str):
        raise FieldError(field, "має бути рядком")
    text = " ".join(value.split())
    if not text:
        raise FieldError(field, "порожнє")
    return text


def _clean_count(field: str, value: object) -> int:
    """Перевіряє ціле число не менше 0; bool не вважається числом."""
    if isinstance(value, bool) or not isinstance(value, int):
        raise FieldError(field, "має бути цілим числом")
    if value < 0:
        raise FieldError(field, "має бути не менше 0")
    return value


class Book(ABC):
    """Абстрактна книга: стан і перевірки спільні, а час читання залежить від підтипу."""

    def __init__(self, title: str, author: str, year: int, pages: int, genre: str) -> None:
        self.title = title
        self.author = author
        self.year = year
        self.pages = pages
        self.genre = genre

    @property
    def title(self) -> str:
        """Назва книги без зайвих пробілів."""
        return self._title

    @title.setter
    def title(self, value: str) -> None:
        self._title = _clean_text("title", value)

    @property
    def author(self) -> str:
        """Автор книги без зайвих пробілів."""
        return self._author

    @author.setter
    def author(self, value: str) -> None:
        self._author = _clean_text("author", value)

    @property
    def year(self) -> int:
        """Рік видання (ціле число не менше 0)."""
        return self._year

    @year.setter
    def year(self, value: int) -> None:
        self._year = _clean_count("year", value)

    @property
    def pages(self) -> int:
        """Кількість сторінок (ціле число не менше 0)."""
        return self._pages

    @pages.setter
    def pages(self, value: int) -> None:
        self._pages = _clean_count("pages", value)

    @property
    def genre(self) -> str:
        """Жанр без зайвих пробілів."""
        return self._genre

    @genre.setter
    def genre(self, value: str) -> None:
        self._genre = _clean_text("genre", value)

    @property
    @abstractmethod
    def kind(self) -> str:
        """Вид книги для підсумку: друкована чи аудіо."""

    @abstractmethod
    def reading_time(self) -> float:
        """Час читання або прослуховування в хвилинах."""

    def _state(self) -> tuple[str, str, int, int, str]:
        return (self._title, self._author, self._year, self._pages, self._genre)

    def __str__(self) -> str:
        return f"{self.title} ({self.author}, {self.year}), {self.pages} стор."

    def __repr__(self) -> str:
        return (
            f"{type(self).__name__}(title={self.title!r}, author={self.author!r}, "
            f"year={self.year!r}, pages={self.pages!r}, genre={self.genre!r})"
        )

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, Book):
            return NotImplemented
        return type(self) is type(other) and self._state() == other._state()

    # Стан змінюється через setter-и, тому об'єкт не можна використовувати як ключ.
    __hash__ = None  # type: ignore[assignment]


class PrintedBook(Book):
    """Друкована книга: 1,5 хвилини на сторінку."""

    @property
    def kind(self) -> str:
        return "друкована"

    def reading_time(self) -> float:
        return self.pages * PRINTED_MINUTES_PER_PAGE


class AudioBook(Book):
    """Аудіокнига: 2 хвилини на сторінку друкованого видання."""

    @property
    def kind(self) -> str:
        return "аудіо"

    @property
    def duration_minutes(self) -> float:
        """Тривалість запису в хвилинах."""
        return self.pages * AUDIO_MINUTES_PER_PAGE

    def reading_time(self) -> float:
        return self.duration_minutes


@dataclass(frozen=True)
class KindTime:
    """Підсумок за видом книги: скільки книг і скільки хвилин."""

    kind: str
    count: int
    minutes: float


@dataclass(frozen=True)
class BookSummary:
    """Незмінний підсумок реєстру; колекції всередині теж незмінні."""

    minimum_year: int
    count: int
    total_pages: int
    genres: tuple[tuple[str, int], ...]
    authors: frozenset[str]
    longest: Readable | None
    top_author: str | None
    top_author_books: int
    total_minutes: float
    kinds: tuple[KindTime, ...]
