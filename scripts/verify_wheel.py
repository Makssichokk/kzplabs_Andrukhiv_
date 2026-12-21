"""Перевіряє wheel у чистому віртуальному середовищі без dev-залежностей."""

import os
import subprocess
import sys
import tempfile
import venv
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def run(command: list[str]) -> subprocess.CompletedProcess[str]:
    """Запускає команду й повертає результат без винятку для ненульового коду."""
    return subprocess.run(command, capture_output=True, text=True, encoding="utf-8", check=False)


def main() -> int:
    """Встановлює wheel з dist/ командою pip install --no-deps і запускає CLI на трьох сценаріях."""
    wheels = sorted((ROOT / "dist").glob("*.whl"))
    if not wheels:
        print("У каталозі dist немає wheel: спершу виконайте python -m build")
        return 1
    wheel = wheels[-1]
    with tempfile.TemporaryDirectory() as temporary:
        environment = Path(temporary) / ".venv-wheel"
        venv.EnvBuilder(with_pip=True).create(environment)
        bin_dir = environment / ("Scripts" if os.name == "nt" else "bin")
        python = str(bin_dir / ("python.exe" if os.name == "nt" else "python"))

        install = run([python, "-m", "pip", "install", "--no-deps", str(wheel)])
        if install.returncode != 0:
            print(install.stdout + install.stderr)
            return 1

        scenarios = (
            ("input.csv", "summary.txt", []),
            ("input_audio.csv", "reading_audio.txt", ["--reading"]),
        )
        for source, baseline, extra in scenarios:
            report = Path(temporary) / f"wheel-{baseline}"
            command = [python, "-m", "kzp_lab07.cli", str(ROOT / "data" / source), str(report)]
            success = run(command + extra)
            expected = (ROOT / "baseline" / baseline).read_text(encoding="utf-8")
            if success.returncode != 0 or report.read_text(encoding="utf-8") != expected:
                print(f"Сценарій {source} не збігається з еталоном {baseline}")
                return 1

        broken = Path(temporary) / "broken.csv"
        broken.write_text("title,author,year,pages,genre\nA,B,2020,abc,C\n", encoding="utf-8")
        missing = Path(temporary) / "must-not-exist.txt"
        failure = run([python, "-m", "kzp_lab07.cli", str(broken), str(missing)])
        if failure.returncode != 1 or missing.exists() or "Рядок 2" not in failure.stderr:
            print("Помилковий сценарій має завершуватися кодом 1 без звіту")
            return 1

        pytest_check = run([python, "-m", "pytest", "--version"])
        if pytest_check.returncode == 0:
            print("У чистому середовищі не повинно бути pytest")
            return 1
    print(f"Wheel {wheel.name}: два успішні сценарії (код 0) і помилковий (код 1) пройдено")
    return 0


if __name__ == "__main__":
    sys.exit(main())
