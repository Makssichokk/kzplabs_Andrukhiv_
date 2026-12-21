"""Тести CLI: коди завершення, повідомлення та відсутність побічних ефектів."""

import os
import subprocess
import sys
from pathlib import Path

import pytest

from kzp_lab07 import cli

ROOT = Path(__file__).resolve().parents[1]
SAMPLE = ROOT / "data" / "input.csv"
AUDIO = ROOT / "data" / "input_audio.csv"
HEADER = "title,author,year,pages,genre\n"


def run(*args: object) -> int:
    """Запускає main зі рядковими аргументами."""
    return cli.main([str(arg) for arg in args])


def test_success_matches_baseline(tmp_path: Path, capsys: pytest.CaptureFixture[str]) -> None:
    """Код 0 і звіт, що збігається з еталоном лабораторної №6."""
    output = tmp_path / "summary.txt"
    assert run(SAMPLE, output) == 0
    assert output.read_bytes() == (ROOT / "baseline" / "summary.txt").read_bytes()
    assert "Звіт записано" in capsys.readouterr().out


def test_reading_flag_matches_baseline(tmp_path: Path) -> None:
    """--reading дає еталонний звіт із часом читання."""
    output = tmp_path / "reading.txt"
    assert run(AUDIO, output, "--reading") == 0
    assert output.read_bytes() == (ROOT / "baseline" / "reading_audio.txt").read_bytes()


def test_minimum_year_options(tmp_path: Path) -> None:
    """--minimum-year і --min-year задають поріг; порожній відбір не є помилкою."""
    first, second = tmp_path / "a.txt", tmp_path / "b.txt"
    assert run(SAMPLE, first, "--minimum-year", "2022") == 0
    assert run(SAMPLE, second, "--min-year", "3000") == 0
    assert "Кількість книг: 2\n" in first.read_text(encoding="utf-8")
    assert "Найдовша книга: немає\n" in second.read_text(encoding="utf-8")


def test_corrupted_csv_gives_exit_code_1(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    """Пошкоджений CSV: код 1, повідомлення з причиною, звіту немає."""
    bad = tmp_path / "bad.csv"
    bad.write_text(HEADER + "A,B,2020,abc,C\n", encoding="utf-8")
    output = tmp_path / "summary.txt"
    assert run(bad, output) == 1
    error = capsys.readouterr().err
    assert "Помилка даних: Рядок 2: поле pages має бути цілим числом" in error
    assert "Причина:" in error
    assert not output.exists()


def test_corrupted_csv_keeps_old_report(tmp_path: Path) -> None:
    """Помилка даних не псує вже наявний звіт."""
    bad = tmp_path / "bad.csv"
    bad.write_text(HEADER + "A,B,2020,abc,C\n", encoding="utf-8")
    output = tmp_path / "summary.txt"
    output.write_text("старий\n", encoding="utf-8")
    assert run(bad, output) == 1
    assert output.read_text(encoding="utf-8") == "старий\n"


def test_missing_file_gives_exit_code_3(tmp_path: Path, capsys: pytest.CaptureFixture[str]) -> None:
    """Відсутній вхідний файл дає код 3."""
    assert run(tmp_path / "немає.csv", tmp_path / "summary.txt") == 3
    assert "Помилка файла" in capsys.readouterr().err


def test_no_arguments_gives_exit_code_2(capsys: pytest.CaptureFixture[str]) -> None:
    """Виклик без аргументів завершується кодом 2."""
    with pytest.raises(SystemExit) as info:
        cli.main([])
    assert info.value.code == 2
    assert "usage" in capsys.readouterr().err


def test_same_input_and_output_gives_exit_code_2(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    """Збіг вхідного й вихідного шляхів — помилка аргументів; вхід не змінюється."""
    path = tmp_path / "books.csv"
    path.write_text(HEADER + "A,B,2020,5,C\n", encoding="utf-8")
    with pytest.raises(SystemExit) as info:
        run(path, path)
    assert info.value.code == 2
    assert "збігаються" in capsys.readouterr().err
    assert path.read_text(encoding="utf-8") == HEADER + "A,B,2020,5,C\n"


def test_non_integer_year_option_gives_exit_code_2(tmp_path: Path) -> None:
    """Нечисловий --minimum-year відхиляє argparse."""
    with pytest.raises(SystemExit) as info:
        run(SAMPLE, tmp_path / "r.txt", "--minimum-year", "abc")
    assert info.value.code == 2


def test_unexpected_error_gives_exit_code_4(
    tmp_path: Path, monkeypatch: pytest.MonkeyPatch, capsys: pytest.CaptureFixture[str]
) -> None:
    """Неочікуваний виняток на межі CLI стає кодом 4."""

    def broken(*_args: object, **_kwargs: object) -> None:
        raise RuntimeError("збій")

    monkeypatch.setattr(cli, "make_summary", broken)
    assert run(SAMPLE, tmp_path / "r.txt") == 4
    assert "Неочікувана помилка: збій" in capsys.readouterr().err


def test_input_file_is_not_modified(tmp_path: Path) -> None:
    """Вхідний файл програма не змінює."""
    before = SAMPLE.read_bytes()
    run(SAMPLE, tmp_path / "r.txt")
    assert SAMPLE.read_bytes() == before


def test_run_as_module(tmp_path: Path) -> None:
    """Запуск через python -m kzp_lab07.cli дає той самий звіт."""
    output = tmp_path / "module.txt"
    env = {**os.environ, "PYTHONPATH": str(ROOT / "src"), "PYTHONIOENCODING": "utf-8"}
    result = subprocess.run(
        [sys.executable, "-m", "kzp_lab07.cli", str(SAMPLE), str(output)],
        capture_output=True,
        text=True,
        encoding="utf-8",
        env=env,
        check=False,
    )
    assert result.returncode == 0
    assert output.read_bytes() == (ROOT / "baseline" / "summary.txt").read_bytes()


def test_import_has_no_side_effects(tmp_path: Path) -> None:
    """Імпорт модулів нічого не виконує й не пише."""
    env = {**os.environ, "PYTHONPATH": str(ROOT / "src")}
    code = "import kzp_lab07.cli, kzp_lab07.models, kzp_lab07.loader, kzp_lab07.analysis"
    result = subprocess.run(
        [sys.executable, "-c", code],
        capture_output=True,
        text=True,
        cwd=tmp_path,
        env=env,
        check=False,
    )
    assert result.returncode == 0
    assert result.stdout == "" and result.stderr == ""
    assert list(tmp_path.iterdir()) == []
