"""Тести моделі: setter-и, спеціальні методи, підтипи, dataclass-и."""

import dataclasses

import pytest

from kzp_lab07.errors import FieldError
from kzp_lab07.models import AudioBook, Book, BookSummary, KindTime, PrintedBook


def make(cls: type[Book] = PrintedBook) -> Book:
    """Створює книгу зі зразковими даними."""
    return cls("Dune", "Frank", 2021, 450, "sf")


def test_book_is_abstract() -> None:
    """Екземпляр абстрактного Book створити не можна."""
    with pytest.raises(TypeError):
        Book("A", "B", 2020, 1, "C")  # type: ignore[abstract]


def test_fields_are_stored() -> None:
    """Конструктор записує всі поля через setter-и."""
    book = make()
    assert (book.title, book.author, book.year, book.pages, book.genre) == (
        "Dune",
        "Frank",
        2021,
        450,
        "sf",
    )


def test_text_fields_are_normalized() -> None:
    """Зайві пробіли в текстових полях прибираються."""
    book = PrintedBook("  Dune   II ", " Frank  Herbert", 2021, 1, "  sf ")
    assert (book.title, book.author, book.genre) == ("Dune II", "Frank Herbert", "sf")


@pytest.mark.parametrize("value", [0, 1, 10**6])
def test_valid_pages(value: int) -> None:
    """Нуль і великі значення сторінок допустимі."""
    book = make()
    book.pages = value
    assert book.pages == value


@pytest.mark.parametrize("value", [-1, 1.5, "10", True, None])
def test_invalid_pages_rejected_and_old_value_kept(value: object) -> None:
    """Хибне значення дає FieldError, а старе значення зберігається."""
    book = make()
    with pytest.raises(FieldError):
        book.pages = value  # type: ignore[assignment]
    assert book.pages == 450


@pytest.mark.parametrize("value", [-2020, 2.0, "2021", False, None])
def test_invalid_year_rejected(value: object) -> None:
    """Рік має бути цілим числом не менше 0."""
    book = make()
    with pytest.raises(FieldError):
        book.year = value  # type: ignore[assignment]
    assert book.year == 2021


@pytest.mark.parametrize("field", ["title", "author", "genre"])
@pytest.mark.parametrize("value", ["", "   ", None, 5])
def test_invalid_text_rejected(field: str, value: object) -> None:
    """Порожній або не рядковий текст відхиляється, старе значення лишається."""
    book = make()
    before = getattr(book, field)
    with pytest.raises(FieldError):
        setattr(book, field, value)
    assert getattr(book, field) == before


def test_field_error_message_and_attributes() -> None:
    """Повідомлення містить назву поля, а сам виняток зберігає поле."""
    with pytest.raises(FieldError) as info:
        PrintedBook("A", "B", 2020, -1, "C")
    assert str(info.value) == "поле pages має бути не менше 0"
    assert info.value.field == "pages"


def test_field_error_is_value_error() -> None:
    """FieldError є підкласом ValueError."""
    assert issubclass(FieldError, ValueError)


def test_str_and_repr() -> None:
    """__str__ призначений читачу, __repr__ — діагностиці."""
    book = make()
    assert str(book) == "Dune (Frank, 2021), 450 стор."
    assert repr(book) == (
        "PrintedBook(title='Dune', author='Frank', year=2021, pages=450, genre='sf')"
    )
    assert repr(make(AudioBook)).startswith("AudioBook(")


def test_equality_same_state() -> None:
    """Однакові за типом і станом об'єкти рівні."""
    assert make() == make()


def test_inequality_after_change() -> None:
    """Зміна поля робить об'єкти нерівними."""
    other = make()
    other.pages = 451
    assert make() != other


def test_subtypes_with_same_fields_are_not_equal() -> None:
    """Друкована книга й аудіокнига з однаковими полями не рівні."""
    assert make(PrintedBook) != make(AudioBook)


def test_eq_returns_not_implemented_for_foreign_type() -> None:
    """Для чужого типу __eq__ повертає NotImplemented, а == дає False."""
    book = make()
    assert book.__eq__("Dune") is NotImplemented
    assert book != "Dune"


def test_book_is_not_hashable() -> None:
    """Змінюваний об'єкт не можна використати як ключ або елемент множини."""
    with pytest.raises(TypeError):
        hash(make())
    with pytest.raises(TypeError):
        {make()}  # noqa: B018


def test_reading_time_printed() -> None:
    """Друкована книга: 1,5 хвилини на сторінку."""
    book = PrintedBook("A", "B", 2020, 100, "C")
    assert book.reading_time() == 150.0
    assert book.kind == "друкована"


def test_reading_time_audio() -> None:
    """Аудіокнига: 2 хвилини на сторінку, тривалість збігається з часом."""
    book = AudioBook("A", "B", 2020, 100, "C")
    assert book.reading_time() == 200.0
    assert book.duration_minutes == 200.0
    assert book.kind == "аудіо"


def test_reading_time_follows_pages_change() -> None:
    """Після зміни pages час читання перераховується."""
    book = PrintedBook("A", "B", 2020, 100, "C")
    book.pages = 10
    assert book.reading_time() == 15.0


def test_zero_pages_give_zero_minutes() -> None:
    """Книга без сторінок має нульовий час."""
    assert AudioBook("A", "B", 2020, 0, "C").reading_time() == 0.0


def test_kind_time_is_frozen_and_hashable() -> None:
    """KindTime незмінний і придатний як ключ словника."""
    item = KindTime("аудіо", 2, 400.0)
    with pytest.raises(dataclasses.FrozenInstanceError):
        item.count = 3  # type: ignore[misc]
    assert {item: 1}[KindTime("аудіо", 2, 400.0)] == 1


def test_dataclass_generates_repr_and_eq() -> None:
    """@dataclass створює __repr__ та __eq__."""
    assert KindTime("a", 1, 2.0) == KindTime("a", 1, 2.0)
    assert repr(KindTime("a", 1, 2.0)) == "KindTime(kind='a', count=1, minutes=2.0)"


def test_book_summary_is_frozen() -> None:
    """BookSummary не можна змінити після створення."""
    summary = BookSummary(2020, 0, 0, (), frozenset(), None, None, 0, 0.0, ())
    with pytest.raises(dataclasses.FrozenInstanceError):
        summary.count = 1  # type: ignore[misc]
    assert isinstance(summary.authors, frozenset)
    assert isinstance(summary.genres, tuple)
