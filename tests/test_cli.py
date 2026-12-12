"""Тести CLI: коди завершення, повідомлення та відсутність побічних ефектів."""

import os
import subprocess
import sys
from pathlib import Path

import pytest

from kzp_lab06 import cli

ROOT = Path(__file__).resolve().parents[1]
SAMPLE = ROOT / "data" / "input.csv"
BASELINE = ROOT / "baseline" / "summary.txt"
HEADER = "title,author,year,pages,genre\n"


def run(*args: object) -> int:
    """Запускає main з рядковими аргументами."""
    return cli.main([str(arg) for arg in args])


def test_success_exit_code_and_report(tmp_path: Path, capsys: pytest.CaptureFixture[str]) -> None:
    """Успішний запуск повертає 0 і створює звіт, що збігається з еталоном."""
    output = tmp_path / "summary.txt"
    assert run(SAMPLE, output) == 0
    assert output.read_text(encoding="utf-8") == BASELINE.read_text(encoding="utf-8")
    assert "Звіт записано" in capsys.readouterr().out


def test_corrupted_csv_gives_exit_code_1(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    """Пошкоджений CSV дає код 1, повідомлення з причиною й не створює звіт."""
    bad = tmp_path / "bad.csv"
    bad.write_text(HEADER + "A,B,2020,abc,C\n", encoding="utf-8")
    output = tmp_path / "summary.txt"
    assert run(bad, output) == 1
    error = capsys.readouterr().err
    assert "Помилка даних: Рядок 2: поле pages має бути цілим числом" in error
    assert "Причина:" in error
    assert not output.exists()


def test_missing_file_gives_exit_code_3(tmp_path: Path, capsys: pytest.CaptureFixture[str]) -> None:
    """Відсутній вхідний файл дає код 3."""
    assert run(tmp_path / "немає.csv", tmp_path / "summary.txt") == 3
    assert "Помилка файла" in capsys.readouterr().err


def test_no_arguments_gives_exit_code_2(capsys: pytest.CaptureFixture[str]) -> None:
    """Виклик без аргументів завершується кодом 2 (помилка аргументів argparse)."""
    with pytest.raises(SystemExit) as info:
        cli.main([])
    assert info.value.code == 2
    assert "usage" in capsys.readouterr().err


def test_unexpected_error_gives_exit_code_4(
    tmp_path: Path, monkeypatch: pytest.MonkeyPatch, capsys: pytest.CaptureFixture[str]
) -> None:
    """Неочікувана помилка не маскується як успіх, а дає код 4."""

    def broken(path: Path) -> list[dict[str, object]]:
        raise RuntimeError("збій")

    monkeypatch.setattr(cli, "load_records", broken)
    assert run(SAMPLE, tmp_path / "summary.txt") == 4
    assert "Неочікувана помилка: збій" in capsys.readouterr().err


def test_input_file_is_not_modified(tmp_path: Path) -> None:
    """Вхідний файл програма не змінює."""
    source = tmp_path / "input.csv"
    source.write_bytes(SAMPLE.read_bytes())
    before = source.read_bytes()
    assert run(source, tmp_path / "summary.txt") == 0
    assert source.read_bytes() == before


def test_stream_option_gives_identical_report(tmp_path: Path) -> None:
    """Потоковий режим дає такий самий текст звіту."""
    assert run(SAMPLE, tmp_path / "list.txt") == 0
    assert run(SAMPLE, tmp_path / "stream.txt", "--stream") == 0
    streamed = (tmp_path / "stream.txt").read_text(encoding="utf-8")
    listed = (tmp_path / "list.txt").read_text(encoding="utf-8")
    assert streamed == listed


def test_minimum_year_option_changes_selection(tmp_path: Path) -> None:
    """Параметр --minimum-year змінює відбір."""
    output = tmp_path / "summary.txt"
    assert run(SAMPLE, output, "--minimum-year", 2022) == 0
    text = output.read_text(encoding="utf-8")
    assert "Відбір: книги, видані з 2022 року" in text
    assert "Кількість книг: 2" in text


def test_empty_selection_still_gives_report(tmp_path: Path) -> None:
    """Порожній відбір не є помилкою: звіт містить нулі."""
    output = tmp_path / "summary.txt"
    assert run(SAMPLE, output, "--minimum-year", 3000) == 0
    assert "Кількість книг: 0" in output.read_text(encoding="utf-8")


def test_header_only_csv_gives_zero_report(tmp_path: Path) -> None:
    """CSV лише із заголовком дає коректний звіт із нулями."""
    source = tmp_path / "empty.csv"
    source.write_text(HEADER, encoding="utf-8")
    output = tmp_path / "summary.txt"
    assert run(source, output) == 0
    assert "Кількість книг: 0" in output.read_text(encoding="utf-8")


def test_output_directory_is_created(tmp_path: Path) -> None:
    """Каталог вихідного файла створюється автоматично."""
    output = tmp_path / "reports" / "summary.txt"
    assert run(SAMPLE, output) == 0
    assert output.exists()


def test_run_as_module(tmp_path: Path) -> None:
    """Запуск через python -m kzp_lab06.cli працює й повертає 0."""
    env = {**os.environ, "PYTHONPATH": str(ROOT / "src"), "PYTHONIOENCODING": "utf-8"}
    output = tmp_path / "summary.txt"
    result = subprocess.run(
        [sys.executable, "-m", "kzp_lab06.cli", str(SAMPLE), str(output)],
        env=env,
        capture_output=True,
        text=True,
        encoding="utf-8",
        check=False,
    )
    assert result.returncode == 0
    assert output.read_text(encoding="utf-8") == BASELINE.read_text(encoding="utf-8")


def test_import_has_no_side_effects(tmp_path: Path) -> None:
    """Імпорт модулів нічого не виводить і не створює файлів."""
    env = {**os.environ, "PYTHONPATH": str(ROOT / "src")}
    modules = ["kzp_lab06", "kzp_lab06.cli", "kzp_lab06.loader", "kzp_lab06.analysis"]
    code = "import " + ", ".join(modules + ["kzp_lab06.reporting"])
    result = subprocess.run(
        [sys.executable, "-c", code],
        env=env,
        cwd=tmp_path,
        capture_output=True,
        text=True,
        check=False,
    )
    assert result.returncode == 0
    assert result.stdout == ""
    assert result.stderr == ""
    assert list(tmp_path.iterdir()) == []
