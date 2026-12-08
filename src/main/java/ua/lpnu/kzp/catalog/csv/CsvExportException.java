package ua.lpnu.kzp.catalog.csv;

/** Перевірюваний виняток помилок експорту, імпорту та формату CSV. */
public class CsvExportException extends Exception {
    private static final long serialVersionUID = 1L;

    public CsvExportException(String message) {
        super(message);
    }

    public CsvExportException(String message, Throwable cause) {
        super(message, cause);
    }
}
