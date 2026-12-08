package ua.lpnu.kzp.catalog.csv;

import java.util.ArrayList;
import java.util.List;

/**
 * Документний CSV-парсер: автомат зі станом «всередині лапок». Кома, подвоєна лапка
 * і перенесення рядка в лапках стають частиною значення; межа запису — \n або \r\n
 * поза лапками. Порожні рядки пропускаються.
 */
public final class CsvParser {
    private CsvParser() {
    }

    public static List<List<String>> parse(String text, char delimiter)
            throws CsvExportException {
        List<List<String>> records = new ArrayList<>();
        List<String> record = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean quoted = false;
        boolean any = false;
        int n = text.length();
        for (int i = 0; i < n; i++) {
            char c = text.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < n && text.charAt(i + 1) == '"') {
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
                any = true;
            } else if (c == delimiter) {
                record.add(field.toString());
                field.setLength(0);
                quoted = false;
                any = true;
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < n && text.charAt(i + 1) == '\n') {
                    i++;
                }
                if (any) {
                    record.add(field.toString());
                    records.add(record);
                }
                record = new ArrayList<>();
                field.setLength(0);
                quoted = false;
                any = false;
            } else {
                field.append(c);
                any = true;
            }
        }
        if (inQuotes) {
            throw new CsvExportException("Не закрито лапки у CSV");
        }
        if (any) {
            record.add(field.toString());
            records.add(record);
        }
        return records;
    }
}
