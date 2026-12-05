/** Формат книжки: фіксована множина значень з українським підписом і кодом для CSV. */
public enum BookFormat {
    PRINTED("друкована", "printed"),
    ELECTRONIC("електронна", "electronic");

    private final String label;
    private final String code;

    BookFormat(String label, String code) {
        this.label = label;
        this.code = code;
    }

    /** @return підпис для звіту */
    public String label() {
        return label;
    }

    /** @return код формату в необов'язковому п'ятому полі CSV */
    public String code() {
        return code;
    }

    /**
     * Шукає формат за кодом з CSV без урахування регістру й пробілів.
     *
     * @param text текст п'ятого поля
     * @return формат або {@code null}, якщо такого коду немає
     */
    public static BookFormat fromCode(String text) {
        String normalized = text.trim().toLowerCase(java.util.Locale.ROOT);
        for (BookFormat format : values()) {
            if (format.code.equals(normalized)) {
                return format;
            }
        }
        return null;
    }
}
