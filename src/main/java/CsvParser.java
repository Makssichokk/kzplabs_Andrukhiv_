import java.util.ArrayList;
import java.util.List;

/**
 * Документний CSV-парсер (автомат зі станом «всередині лапок»). На відміну від {@code split(",")},
 * враховує коми, подвоєні лапки й перенесення рядка всередині значення.
 */
public final class CsvParser {

    private CsvParser() {
    }

    /**
     * Розбирає весь документ. Межею запису є {@code \n} або {@code \r\n} поза лапками;
     * порожні рядки пропускаються.
     *
     * @param text текст CSV
     * @return записи, кожен — список значень
     * @throws CsvExportException якщо лапки не закрито
     */
    public static List<List<String>> parse(String text) throws CsvExportException {
        List<List<String>> records = new ArrayList<>();
        List<String> record = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    field.append(c);
                }
            } else if (c == '"' && field.length() == 0 && !quoted) {
                inQuotes = true;
                quoted = true;
            } else if (c == ',') {
                record.add(field.toString());
                field.setLength(0);
                quoted = false;
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                finishRecord(records, record, field, quoted);
                record = new ArrayList<>();
                quoted = false;
            } else {
                field.append(c);
            }
        }
        if (inQuotes) {
            throw new CsvExportException("Не закрито лапки у CSV.");
        }
        finishRecord(records, record, field, quoted);
        return records;
    }

    private static void finishRecord(List<List<String>> records, List<String> record, StringBuilder field,
                                     boolean quoted) {
        if (record.isEmpty() && field.length() == 0 && !quoted) {
            return;
        }
        record.add(field.toString());
        field.setLength(0);
        records.add(record);
    }
}
