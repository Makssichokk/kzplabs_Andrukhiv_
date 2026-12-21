"""Винятки пакета."""


class FieldError(ValueError):
    """Хибне значення поля об'єкта: його кидають setter-и моделі."""

    def __init__(self, field: str, problem: str) -> None:
        super().__init__(f"поле {field} {problem}")
        self.field = field
        self.problem = problem


class DataError(ValueError):
    """Помилка формату або значення вхідних даних із номером рядка й назвою поля."""

    def __init__(self, message: str, line: int | None = None, field: str | None = None) -> None:
        super().__init__(message)
        self.line = line
        self.field = field
