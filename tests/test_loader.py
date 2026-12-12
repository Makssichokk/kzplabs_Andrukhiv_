"""Тести читання та перетворення CSV."""

import inspect
from pathlib import Path

import pytest

from kzp_lab06.errors import DataError
from kzp_lab06.loader import iter_records, load_records, parse_row, preview

ROOT = Path(__file__).resolve().parents[1]
HEADER = "title,author,year,pages,genre\n"


def write_csv(tmp_path: Path, text: str, name: str = "input.csv") -> Path:
    """Записує текст у тимчасовий CSV-файл без перетворення переносів рядків."""
    path = tmp_path / name
    path.write_bytes(text.encode("utf-8"))
    return path


def test_parse_row_converts_types() -> None:
    """Перевіряє перетворення текстових і числових полів."""
    row = {
        "title": "Кобзар",
        "author": "Тарас Шевченко",
        "year": "2020",
        "pages": "300",
        "genre": "Поезія",
    }
    record = parse_row(row, 2)
    assert record == {
        "title": "Кобзар",
        "author": "Тарас Шевченко",
        "year": 2020,
        "pages": 300,
        "genre": "Поезія",
    }
    assert isinstance(record["year"], int)
    assert isinstance(record["pages"], int)


def test_parse_row_normalizes_whitespace() -> None:
    """Перевіряє, що зайві пробіли в текстових полях прибираються."""
    row = {
        "title": "  Тіні   забутих  предків ",
        "author": " А  Б ",
        "year": " 2021 ",
        "pages": "5",
        "genre": " Повість",
    }
    record = parse_row(row, 2)
    assert record["title"] == "Тіні забутих предків"
    assert record["author"] == "А Б"
    assert record["year"] == 2021
    assert record["genre"] == "Повість"


def test_load_sample_file() -> None:
    """Перевіряє читання контрольного файла data/input.csv."""
    records = load_records(ROOT / "data" / "input.csv")
    assert len(records) == 8
    assert records[3]["title"] == "Кобзар"
    assert records[3]["year"] == 2020
    assert records[0]["pages"] == 320


def test_title_with_comma_and_quotes_is_read_correctly(tmp_path: Path) -> None:
    """Перевіряє назву з комою та лапками, яку екранує сам модуль csv."""
    path = write_csv(tmp_path, HEADER + '"Місто, яке ""читає""",Автор,2022,320,Роман\n')
    records = load_records(path)
    assert records[0]["title"] == 'Місто, яке "читає"'
    assert records[0]["pages"] == 320


def test_header_only_gives_empty_list(tmp_path: Path) -> None:
    """Файл лише із заголовком дає порожній список без помилки."""
    assert load_records(write_csv(tmp_path, HEADER)) == []


def test_empty_file_raises_data_error(tmp_path: Path) -> None:
    """Повністю порожній файл не має заголовка."""
    with pytest.raises(DataError, match="Порожній CSV: немає заголовка"):
        load_records(write_csv(tmp_path, ""))


def test_only_blank_lines_raises_data_error(tmp_path: Path) -> None:
    """Файл лише з порожніх рядків не має заголовка."""
    with pytest.raises(DataError, match="немає заголовка"):
        load_records(write_csv(tmp_path, "\n\n\n"))


def test_missing_columns_are_reported(tmp_path: Path) -> None:
    """Відсутні стовпці перелічуються в повідомленні."""
    path = write_csv(tmp_path, "title,author,year\nA,B,2020\n")
    with pytest.raises(DataError, match="Відсутні стовпці: pages, genre"):
        load_records(path)


def test_extra_column_is_ignored(tmp_path: Path) -> None:
    """Зайвий стовпець у заголовку не впливає на записи."""
    path = write_csv(tmp_path, "title,author,year,pages,genre,note\nA,B,2020,10,C,x\n")
    assert load_records(path)[0]["title"] == "A"


@pytest.mark.parametrize("pages", ["abc", "12.5", "1_000", "٣"])
def test_bad_pages_text_reports_row_and_field(tmp_path: Path, pages: str) -> None:
    """Хибний запис числа дає DataError з номером рядка й назвою поля."""
    path = write_csv(tmp_path, HEADER + f"A,B,2020,{pages},C\n")
    with pytest.raises(DataError, match="Рядок 2: поле pages має бути цілим числом"):
        load_records(path)


def test_bad_year_reports_row_and_field(tmp_path: Path) -> None:
    """Хибний рік дає DataError з номером рядка й назвою поля."""
    path = write_csv(tmp_path, HEADER + "A,B,2020,10,C\nA,B,abc,10,C\n")
    with pytest.raises(DataError, match="Рядок 3: поле year має бути цілим числом"):
        load_records(path)


@pytest.mark.parametrize(
    ("field", "line"),
    [("year", "A,B,-1,10,C"), ("pages", "A,B,2020,-5,C")],
)
def test_negative_numbers_are_rejected(tmp_path: Path, field: str, line: str) -> None:
    """Від'ємні значення заборонені."""
    path = write_csv(tmp_path, HEADER + line + "\n")
    with pytest.raises(DataError, match=f"поле {field} має бути не менше 0"):
        load_records(path)


def test_zero_values_are_accepted(tmp_path: Path) -> None:
    """Нуль є допустимим граничним значенням."""
    record = load_records(write_csv(tmp_path, HEADER + "A,B,0,0,C\n"))[0]
    assert record["year"] == 0
    assert record["pages"] == 0


def test_missing_value_in_short_row(tmp_path: Path) -> None:
    """Відсутнє значення в короткому рядку вважається порожнім полем."""
    path = write_csv(tmp_path, HEADER + "A,B,2020,100\n")
    with pytest.raises(DataError, match="Рядок 2: поле genre порожнє"):
        load_records(path)


def test_too_many_fields(tmp_path: Path) -> None:
    """Зайві значення в рядку дають окрему помилку."""
    path = write_csv(tmp_path, HEADER + "A,B,2020,100,C,зайве\n")
    with pytest.raises(DataError, match="Рядок 2: забагато полів"):
        load_records(path)


@pytest.mark.parametrize("line", [",B,2020,10,C", "A,   ,2020,10,C", "A,B,2020,10,"])
def test_empty_text_fields_are_rejected(tmp_path: Path, line: str) -> None:
    """Порожні або складені з пробілів текстові поля заборонені."""
    path = write_csv(tmp_path, HEADER + line + "\n")
    with pytest.raises(DataError, match="порожнє"):
        load_records(path)


def test_error_keeps_original_cause(tmp_path: Path) -> None:
    """raise ... from зберігає першопричину в __cause__."""
    path = write_csv(tmp_path, HEADER + "A,B,2020,abc,C\n")
    with pytest.raises(DataError) as info:
        load_records(path)
    assert isinstance(info.value.__cause__, ValueError)


def test_line_number_counts_physical_lines(tmp_path: Path) -> None:
    """Після багаторядкового запису номер рядка рахується за фізичними рядками."""
    text = HEADER + '"Назва\nз переносом",A,2020,10,C\nA,B,2020,bad,C\n'
    with pytest.raises(DataError, match="Рядок 4: поле pages"):
        load_records(write_csv(tmp_path, text))


def test_crlf_and_bom_are_supported(tmp_path: Path) -> None:
    """Файл із CRLF і BOM читається так само, як звичайний."""
    text = "\ufeff" + HEADER.replace("\n", "\r\n") + "A,B,2020,10,C\r\n"
    records = load_records(write_csv(tmp_path, text))
    assert records[0]["title"] == "A"


def test_non_utf8_file_gives_data_error(tmp_path: Path) -> None:
    """Файл не в UTF-8 дає DataError із причиною UnicodeDecodeError."""
    path = tmp_path / "cp1251.csv"
    path.write_bytes(HEADER.encode("utf-8") + "Книга,Автор,2020,10,Жанр\n".encode("cp1251"))
    with pytest.raises(DataError, match="UTF-8") as info:
        load_records(path)
    assert isinstance(info.value.__cause__, UnicodeDecodeError)


def test_duplicate_rows_are_kept(tmp_path: Path) -> None:
    """Дублікати рядків не є помилкою: вони лишаються окремими записами."""
    path = write_csv(tmp_path, HEADER + "A,B,2020,10,C\nA,B,2020,10,C\n")
    assert len(load_records(path)) == 2


def test_missing_file_raises_oserror(tmp_path: Path) -> None:
    """Відсутній файл дає OSError, який обробляє межа CLI."""
    with pytest.raises(FileNotFoundError):
        load_records(tmp_path / "немає.csv")


def test_iter_records_is_a_lazy_generator(tmp_path: Path) -> None:
    """Генератор не читає файл, доки з нього не запитано перший запис."""
    path = write_csv(tmp_path, "")
    records = iter_records(path)
    assert inspect.isgenerator(records)
    with pytest.raises(DataError):
        next(records)


def test_preview_does_not_read_whole_file(tmp_path: Path) -> None:
    """islice бере перші записи; помилка в далекому рядку не виникає."""
    text = HEADER + "A,B,2020,10,C\nA,B,2020,20,C\nA,B,2020,bad,C\n"
    path = write_csv(tmp_path, text)
    assert [record["pages"] for record in preview(path, 2)] == [10, 20]
    with pytest.raises(DataError):
        load_records(path)
