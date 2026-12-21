"""Тести завантаження CSV: підтипи, помилки з номером рядка, крайові випадки."""

from pathlib import Path

import pytest

from kzp_lab07.errors import DataError
from kzp_lab07.loader import (
    AUDIO_MARK,
    build_book,
    choose_class,
    iter_books,
    load_books,
)
from kzp_lab07.models import AudioBook, PrintedBook

HEADER = "title,author,year,pages,genre\n"
ROOT = Path(__file__).resolve().parents[1]


def write(tmp_path: Path, body: str, header: str = HEADER) -> Path:
    """Записує CSV у тимчасовий файл."""
    path = tmp_path / "books.csv"
    path.write_text(header + body, encoding="utf-8", newline="")
    return path


def test_sample_file_loads_as_printed_books() -> None:
    """data/input.csv містить 8 друкованих книг."""
    books = load_books(ROOT / "data" / "input.csv")
    assert len(books) == 8
    assert all(type(book) is PrintedBook for book in books)


def test_audio_sample_has_both_subtypes() -> None:
    """data/input_audio.csv дає і PrintedBook, і AudioBook."""
    kinds = {type(book) for book in load_books(ROOT / "data" / "input_audio.csv")}
    assert kinds == {PrintedBook, AudioBook}


def test_types_after_reading(tmp_path: Path) -> None:
    """Рік і сторінки стають int, текст лишається str."""
    book = load_books(write(tmp_path, "Dune,Frank,2021,450,sf\n"))[0]
    assert isinstance(book.year, int) and isinstance(book.pages, int)
    assert (book.title, book.genre) == ("Dune", "sf")


def test_comma_and_quotes_in_title(tmp_path: Path) -> None:
    """Назва з комою й лапками читається коректно."""
    path = write(tmp_path, '"Місто, яке читає",Олена,2022,320,Роман\n"Книга ""Мрія""",А,2019,1,П\n')
    books = load_books(path)
    assert books[0].title == "Місто, яке читає"
    assert books[1].title == 'Книга "Мрія"'


@pytest.mark.parametrize(
    ("title", "expected"),
    [
        ("Dune", PrintedBook),
        ("Dune (audio)", AudioBook),
        ("Dune (AUDIO)", AudioBook),
        ("Dune (Audio)  ", AudioBook),
        ("Dune(audio)", AudioBook),
        ("(audio) Dune", PrintedBook),
        ("Dune (audio) 2", PrintedBook),
    ],
)
def test_choose_class(title: str, expected: type) -> None:
    """Підтип визначає суфікс (audio) лише в кінці назви, регістр не важливий."""
    assert choose_class(title) is expected


def test_audio_mark_constant() -> None:
    """Правило зібрано в константі AUDIO_MARK."""
    assert AUDIO_MARK == "(audio)"


def test_audio_title_keeps_suffix(tmp_path: Path) -> None:
    """Суфікс лишається частиною назви."""
    book = load_books(write(tmp_path, "Dune (audio),Frank,2021,100,sf\n"))[0]
    assert isinstance(book, AudioBook) and book.title == "Dune (audio)"
    assert book.reading_time() == 200.0


def test_header_only_gives_empty_list(tmp_path: Path) -> None:
    """Файл лише із заголовком дає порожній список."""
    assert load_books(write(tmp_path, "")) == []


def test_completely_empty_file(tmp_path: Path) -> None:
    """Повністю порожній файл — помилка без заголовка."""
    path = tmp_path / "empty.csv"
    path.write_text("", encoding="utf-8")
    with pytest.raises(DataError, match="Порожній CSV: немає заголовка"):
        load_books(path)


def test_only_blank_lines(tmp_path: Path) -> None:
    """Файл з одних порожніх рядків теж без заголовка."""
    path = tmp_path / "blank.csv"
    path.write_text("\n\n\n", encoding="utf-8")
    with pytest.raises(DataError, match="немає заголовка"):
        load_books(path)


def test_missing_column(tmp_path: Path) -> None:
    """Відсутні стовпці перелічуються в повідомленні."""
    path = write(tmp_path, "A,B,2020\n", header="title,author,year\n")
    with pytest.raises(DataError) as info:
        load_books(path)
    assert str(info.value) == "Відсутні стовпці: pages, genre"


def test_extra_column_in_header_is_ignored(tmp_path: Path) -> None:
    """Зайвий стовпець у заголовку ігнорується."""
    path = write(tmp_path, "A,B,2020,5,C,x\n", header=HEADER.strip() + ",note\n")
    assert load_books(path)[0].pages == 5


@pytest.mark.parametrize("text", ["abc", "12.5", "1_000", "1e3", "٣"])
def test_bad_pages_text(tmp_path: Path, text: str) -> None:
    """Хибний запис числа дає DataError з номером рядка, полем і причиною."""
    with pytest.raises(DataError) as info:
        load_books(write(tmp_path, f"A,B,2020,{text},C\n"))
    assert str(info.value) == "Рядок 2: поле pages має бути цілим числом"
    assert (info.value.line, info.value.field) == (2, "pages")
    assert isinstance(info.value.__cause__, ValueError)


def test_bad_year(tmp_path: Path) -> None:
    """Хибний рік називає поле year."""
    with pytest.raises(DataError, match="Рядок 2: поле year має бути цілим числом"):
        load_books(write(tmp_path, "A,B,x,5,C\n"))


@pytest.mark.parametrize("field", ["year", "pages"])
def test_negative_numbers_rejected_by_setter(tmp_path: Path, field: str) -> None:
    """Від'ємні значення відхиляє setter моделі; причиною є FieldError."""
    row = "A,B,-1,5,C\n" if field == "year" else "A,B,2020,-5,C\n"
    with pytest.raises(DataError) as info:
        load_books(write(tmp_path, row))
    assert str(info.value) == f"Рядок 2: поле {field} має бути не менше 0"
    assert type(info.value.__cause__).__name__ == "FieldError"


def test_zero_values_are_valid(tmp_path: Path) -> None:
    """Нуль допустимий для року й сторінок."""
    book = load_books(write(tmp_path, "A,B,0,0,C\n"))[0]
    assert (book.year, book.pages) == (0, 0)


@pytest.mark.parametrize("field", ["title", "author", "genre"])
def test_empty_text_fields(tmp_path: Path, field: str) -> None:
    """Порожнє текстове поле дає DataError із назвою поля."""
    values = {"title": "A", "author": "B", "genre": "C"}
    values[field] = "  "
    row = f"{values['title']},{values['author']},2020,5,{values['genre']}\n"
    with pytest.raises(DataError, match=f"Рядок 2: поле {field} порожнє"):
        load_books(write(tmp_path, row))


def test_missing_value_in_short_row(tmp_path: Path) -> None:
    """Короткий рядок: відсутнє значення — помилка про порожнє поле."""
    with pytest.raises(DataError, match="Рядок 2: поле genre порожнє"):
        load_books(write(tmp_path, "A,B,2020,5\n"))


def test_too_many_fields(tmp_path: Path) -> None:
    """Зайві значення в рядку дають помилку «забагато полів»."""
    with pytest.raises(DataError, match="Рядок 2: забагато полів"):
        load_books(write(tmp_path, "A,B,2020,5,C,D\n"))


def test_physical_line_number_after_multiline_record(tmp_path: Path) -> None:
    """Номер рядка — фізичний рядок кінця запису."""
    body = '"Дві\nрядки",A,2020,5,C\nA,B,2020,x,C\n'
    with pytest.raises(DataError, match="Рядок 4:"):
        load_books(write(tmp_path, body))


def test_crlf_and_bom(tmp_path: Path) -> None:
    """CRLF і BOM на початку файла не заважають читанню."""
    path = tmp_path / "bom.csv"
    path.write_bytes(("\ufeff" + HEADER + "A,B,2020,5,C\n").replace("\n", "\r\n").encode("utf-8"))
    assert load_books(path)[0].title == "A"


def test_duplicates_are_kept(tmp_path: Path) -> None:
    """Дублікати рядків зберігаються як окремі книги."""
    books = load_books(write(tmp_path, "A,B,2020,5,C\nA,B,2020,5,C\n"))
    assert len(books) == 2 and books[0] == books[1]


def test_not_utf8(tmp_path: Path) -> None:
    """Файл не в UTF-8 дає DataError із причиною UnicodeDecodeError."""
    path = tmp_path / "latin.csv"
    path.write_bytes(HEADER.encode("utf-8") + "Кн,А,2020,5,Ж\n".encode("cp1251"))
    with pytest.raises(DataError) as info:
        load_books(path)
    assert isinstance(info.value.__cause__, UnicodeDecodeError)


def test_missing_file_raises_os_error(tmp_path: Path) -> None:
    """Відсутній файл — OSError, а не DataError."""
    with pytest.raises(OSError):
        load_books(tmp_path / "немає.csv")


def test_iter_books_is_lazy(tmp_path: Path) -> None:
    """Генератор віддає записи по одному, помилка в кінці не заважає першим."""
    iterator = iter_books(write(tmp_path, "A,B,2020,5,C\nA,B,2020,x,C\n"))
    assert next(iterator).title == "A"
    with pytest.raises(DataError):
        next(iterator)


def test_build_book_rejects_row_with_none_key() -> None:
    """build_book відхиляє рядок із зайвими значеннями."""
    row = {"title": "A", "author": "B", "year": "1", "pages": "1", "genre": "C", None: ["x"]}
    with pytest.raises(DataError, match="забагато полів"):
        build_book(row, 7)
