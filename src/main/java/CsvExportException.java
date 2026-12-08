/** Перевірюваний виняток для помилок експорту й імпорту CSV; зберігає причину, якщо вона є. */
public class CsvExportException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * @param message повідомлення
     */
    public CsvExportException(String message) {
        super(message);
    }

    /**
     * @param message повідомлення
     * @param cause   початкова причина (наприклад, {@link java.io.IOException})
     */
    public CsvExportException(String message, Throwable cause) {
        super(message, cause);
    }
}
