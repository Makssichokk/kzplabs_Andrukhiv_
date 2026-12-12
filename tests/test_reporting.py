"""Тести формування та запису звіту."""

from pathlib import Path

from kzp_lab06.analysis import make_summary
from kzp_lab06.loader import load_records
from kzp_lab06.reporting import format_report, write_report

ROOT = Path(__file__).resolve().parents[1]


def test_format_report_matches_baseline() -> None:
    """Текст звіту для контрольного файла збігається з еталоном."""
    summary = make_summary(load_records(ROOT / "data" / "input.csv"))
    expected = (ROOT / "baseline" / "summary.txt").read_text(encoding="utf-8")
    assert format_report(summary) == expected


def test_format_report_lines() -> None:
    """Звіт містить кількість, сторінки, найдовшу книгу, жанри й авторів."""
    summary = make_summary(load_records(ROOT / "data" / "input.csv"))
    lines = format_report(summary).splitlines()
    assert lines[2] == "Кількість книг: 6"
    assert lines[3] == "Сумарна кількість сторінок: 1610"
    assert lines[4] == "Найдовша книга: Тигролови (Іван Багряний, 2021), 350 стор."
    assert "Автори (5):" in lines


def test_format_report_is_deterministic_for_any_order() -> None:
    """Порядок рядків у вході не впливає на текст звіту."""
    records = load_records(ROOT / "data" / "input.csv")
    first = format_report(make_summary(records))
    second = format_report(make_summary(list(reversed(records))))
    assert first == second


def test_format_report_for_empty_summary() -> None:
    """Порожній звіт містить нулі й не падає."""
    text = format_report(make_summary([]))
    assert "Кількість книг: 0" in text
    assert "Сумарна кількість сторінок: 0" in text
    assert "Найдовша книга: немає" in text
    assert "Автори (0):" in text
    assert text.endswith("\n")


def test_write_report_writes_utf8_with_lf(tmp_path: Path) -> None:
    """Звіт записується в UTF-8 з переносом рядка \\n."""
    output = tmp_path / "report.txt"
    write_report(output, "Готово\nДругий рядок\n")
    assert output.read_bytes() == "Готово\nДругий рядок\n".encode()
    assert output.read_text(encoding="utf-8") == "Готово\nДругий рядок\n"


def test_write_report_creates_missing_directories(tmp_path: Path) -> None:
    """Каталог для звіту створюється автоматично."""
    output = tmp_path / "reports" / "nested" / "summary.txt"
    write_report(output, "ok\n")
    assert output.read_text(encoding="utf-8") == "ok\n"


def test_write_report_overwrites_existing_file(tmp_path: Path) -> None:
    """Повторний запис замінює старий вміст."""
    output = tmp_path / "report.txt"
    write_report(output, "старий вміст, довший за новий\n")
    write_report(output, "новий\n")
    assert output.read_text(encoding="utf-8") == "новий\n"
