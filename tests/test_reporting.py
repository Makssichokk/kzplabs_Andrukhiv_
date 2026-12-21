"""Тести звіту та контекстного менеджера ReportWriter."""

from pathlib import Path

import pytest

from kzp_lab07.analysis import make_summary
from kzp_lab07.models import AudioBook, PrintedBook
from kzp_lab07.reporting import ReportWriter, format_report, write_report


def books() -> list:
    """Невеликий набір з обома підтипами."""
    return [
        PrintedBook("Тигролови", "Іван", 2021, 350, "Роман"),
        AudioBook("Кобзар (audio)", "Тарас", 2020, 100, "Поезія"),
        PrintedBook("Стара", "Іван", 2018, 10, "Драма"),
    ]


def test_full_report_text() -> None:
    """Повний текст базового звіту."""
    expected = (
        "Бібліотека: звіт\n"
        "Відбір: книги, видані з 2020 року\n"
        "Кількість книг: 2\n"
        "Сумарна кількість сторінок: 450\n"
        "Найдовша книга: Тигролови (Іван, 2021), 350 стор.\n"
        "Кількість книг за жанрами:\n"
        "  Поезія: 1\n"
        "  Роман: 1\n"
        "Автори (2):\n"
        "  Іван\n"
        "  Тарас\n"
    )
    assert format_report(make_summary(books())) == expected


def test_reading_section() -> None:
    """З reading=True додається розділ про час читання й топ автора."""
    text = format_report(make_summary(books()), reading=True)
    assert text.endswith(
        "Час читання, хв:\n"
        "  аудіо: 200.0 хв (книг: 1)\n"
        "  друкована: 525.0 хв (книг: 1)\n"
        "Усього: 725.0 хв\n"
        "Топ автора: Іван (книг: 1)\n"
    )


def test_empty_report() -> None:
    """Порожній відбір дає звіт з нулями."""
    text = format_report(make_summary(books(), 3000), reading=True)
    assert "Кількість книг: 0\n" in text
    assert "Найдовша книга: немає\n" in text
    assert "Автори (0):\n" in text
    assert text.endswith("Усього: 0.0 хв\nТоп автора: немає\n")


def test_report_independent_of_order() -> None:
    """Порядок книг не впливає на текст звіту."""
    forward = format_report(make_summary(books()), reading=True)
    backward = format_report(make_summary(list(reversed(books()))), reading=True)
    assert forward == backward


def test_write_report_utf8_and_newlines(tmp_path: Path) -> None:
    """Звіт записується в UTF-8 з \\n, каталог створюється."""
    target = tmp_path / "нова" / "report.txt"
    write_report(target, "Бібліотека\nрядок\n")
    assert target.read_bytes() == "Бібліотека\nрядок\n".encode()
    assert not target.with_name("report.txt.tmp").exists()


def test_write_report_overwrites(tmp_path: Path) -> None:
    """Повторний запис замінює старий звіт."""
    target = tmp_path / "r.txt"
    write_report(target, "старий\n")
    write_report(target, "новий\n")
    assert target.read_text(encoding="utf-8") == "новий\n"


def test_writer_closes_file_after_success(tmp_path: Path) -> None:
    """Після успішного блоку файл закрито, а звіт на місці."""
    writer = ReportWriter(tmp_path / "r.txt")
    assert writer.closed
    with writer:
        assert not writer.closed
        writer.write("текст\n")
    assert writer.closed
    assert (tmp_path / "r.txt").read_text(encoding="utf-8") == "текст\n"


def test_writer_keeps_old_report_on_exception(tmp_path: Path) -> None:
    """Виняток у блоці: файл закрито, чернетку видалено, старий звіт лишається."""
    target = tmp_path / "r.txt"
    target.write_text("старий\n", encoding="utf-8")
    writer = ReportWriter(target)
    with pytest.raises(RuntimeError, match="збій"), writer:
        writer.write("половина")
        raise RuntimeError("збій")
    assert writer.closed
    assert target.read_text(encoding="utf-8") == "старий\n"
    assert not target.with_name("r.txt.tmp").exists()


def test_writer_does_not_create_report_on_exception(tmp_path: Path) -> None:
    """Якщо старого звіту не було, після помилки його немає й тепер."""
    target = tmp_path / "r.txt"
    with pytest.raises(RuntimeError), ReportWriter(target) as writer:
        writer.write("x")
        raise RuntimeError("збій")
    assert not target.exists()


def test_write_outside_block_fails(tmp_path: Path) -> None:
    """Писати у ReportWriter поза блоком with не можна."""
    with pytest.raises(ValueError, match="не відкрито"):
        ReportWriter(tmp_path / "r.txt").write("x")
