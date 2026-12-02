import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Ручна самоперевірка лабораторної №3 (JUnit на рівні 1 не використовується). */
public final class Lab03Check {

    private static int total;
    private static int failed;

    private Lab03Check() {
    }

    private static void check(boolean condition, String name) {
        total++;
        if (!condition) {
            failed++;
            System.out.println("ПОМИЛКА: " + name);
        }
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-9;
    }

    private static boolean rejects(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    private static String message(Runnable action) {
        try {
            action.run();
            return "";
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    public static void main(String[] args) {
        // Абстрактний базовий тип
        check(Modifier.isAbstract(Book.class.getModifiers()), "Book абстрактний");
        check(Book.class.isAssignableFrom(PrintedBook.class), "PrintedBook є Book");
        check(Book.class.isAssignableFrom(ElectronicBook.class), "ElectronicBook є Book");

        // Підтипи: різна поведінка
        Book printed = new PrintedBook("Місто", "Підмогильний", 320, 300.0);
        Book electronic = new ElectronicBook("Місто", "Підмогильний", 320, 300.0);
        check(near(printed.readingCost(), 300.0), "вартість друкованої = ціна");
        check(near(electronic.readingCost(), 240.0), "вартість електронної = 80% ціни");
        check(printed.getFormat() == BookFormat.PRINTED, "формат друкованої");
        check(electronic.getFormat() == BookFormat.ELECTRONIC, "формат електронної");
        check(printed.readingCost() != electronic.readingCost(), "різні вартості за однакових даних");

        // Поліморфізм: змішаний список
        List<Book> mixed = new ArrayList<>();
        mixed.add(printed);
        mixed.add(electronic);
        mixed.add(new ElectronicBook("Захар Беркут", "Франко", 410, 100.0));
        double sum = 0;
        for (Book book : mixed) {
            sum += book.readingCost();
        }
        check(near(sum, 620.0), "сума вартостей у List<Book> різних підтипів");

        // enum
        check(BookFormat.values().length == 2, "enum має два значення");
        check("друкована".equals(BookFormat.PRINTED.label()), "підпис PRINTED");
        check("електронна".equals(BookFormat.ELECTRONIC.label()), "підпис ELECTRONIC");
        check(BookFormat.fromCode(" Electronic ") == BookFormat.ELECTRONIC, "код без урахування регістру");
        check(BookFormat.fromCode("pdf") == null, "невідомий код дає null");

        // equals / hashCode / HashSet
        Book p1 = new PrintedBook("Місто", "Підмогильний", 320, 300.0);
        Book p2 = new PrintedBook("Місто", "Підмогильний", 100, 10.0);
        Set<Book> set = new HashSet<>();
        set.add(p1);
        set.add(p2);
        check(p1.equals(p2), "однакові клас, назва й автор рівні");
        check(p1.hashCode() == p2.hashCode(), "рівні об'єкти мають однаковий hashCode");
        check(set.size() == 1, "HashSet: один елемент");
        check(!printed.equals(electronic), "різні підтипи нерівні");
        set.add(electronic);
        check(set.size() == 2, "HashSet: різні підтипи дають два елементи");
        set.add(new PrintedBook("Місто", "Інший автор", 1, 1.0));
        check(set.size() == 3, "HashSet: інший автор дає новий елемент");
        check(!p1.equals(null), "equals(null) = false");
        check(p1.equals(p1), "рефлексивність");
        check(p1.equals(p2) && p2.equals(p1), "симетричність");

        // Фабрика й сумісність CSV
        check(BookFactory.fromCsv("Т;А;10;5.5") instanceof PrintedBook, "4 поля дають PrintedBook");
        check(BookFactory.fromCsv("Т;А;10;5.5;printed") instanceof PrintedBook, "printed дає PrintedBook");
        check(BookFactory.fromCsv("Т;А;10;5.5;electronic") instanceof ElectronicBook, "electronic дає ElectronicBook");
        check(near(BookFactory.fromCsv("Т;А;10;249,50").getPrice(), 249.5), "кома в ціні");
        check("Неправильна кількість полів.".equals(message(() -> BookFactory.fromCsv("Т;А;10;5;extra"))),
                "зайве п'яте поле: повідомлення як у лабораторній №2");
        check("Неправильна кількість полів.".equals(message(() -> BookFactory.fromCsv("Т;А;10"))), "3 поля");
        check("Неправильний формат числових даних.".equals(message(() -> BookFactory.fromCsv("Т;А;abc;5"))),
                "нечислові сторінки");
        check("Порожній рядок.".equals(message(() -> BookFactory.fromCsv("  "))), "порожній рядок");

        // Негативні випадки в підтипах
        check(rejects(() -> new PrintedBook(null, "А", 10, 1)), "null назва");
        check(rejects(() -> new PrintedBook("   ", "А", 10, 1)), "порожня назва");
        check(rejects(() -> new ElectronicBook("Т", "", 10, 1)), "порожній автор");
        check(rejects(() -> new ElectronicBook("Т", "А", 0, 1)), "0 сторінок");
        check(rejects(() -> new PrintedBook("Т", "А", -3, 1)), "від'ємні сторінки");
        check(rejects(() -> new PrintedBook("Т", "А", 10, -0.01)), "від'ємна ціна");
        check(rejects(() -> new ElectronicBook("Т", "А", 10, Double.NaN)), "ціна NaN");
        check(rejects(() -> new ElectronicBook("Т", "А", 10, Double.POSITIVE_INFINITY)), "ціна Infinity");
        check(!rejects(() -> new PrintedBook("Т", "А", 1, 0.0)), "межові значення допустимі");

        // Звіт: показники лабораторної №2 не змінилися
        List<String> lines = List.of(
                "Місто;Валер'ян Підмогильний;320;300.00",
                "Тіні забутих предків;Михайло Коцюбинський;240;249,50",
                "Захар Беркут;Іван Франко;410;189.25",
                "Лісова пісня;Леся Українка;190;199.00",
                "Intermezzo;Михайло Коцюбинський;220;209.00",
                "Кобзар;Тарас Шевченко;300");
        String report = CatalogReport.build(CatalogReport.load(lines));
        check(report.contains("Кількість коректних книжок: 5"), "звіт: кількість");
        check(report.contains("Середня кількість сторінок: 276.00"), "звіт: середня кількість сторінок");
        check(report.contains("Найдорожча книжка: Місто (Валер'ян Підмогильний), 300.00 грн"), "звіт: найдорожча");
        check(report.contains("Сумарна вартість каталогу: 1146.75 грн"), "звіт: сума");
        check(report.contains("Рядок 6: Неправильна кількість полів."), "звіт: помилка рядка");
        check(!report.contains("Вартість читання"), "без параметра розділу вартості читання немає");

        // Розділ вартості читання
        String costs = CatalogReport.buildReadingCosts(mixed);
        check(costs.contains("Місто (Підмогильний, електронна): 240.00 грн"), "розділ: електронна");
        check(costs.contains("Сумарна вартість читання: 620.00 грн"), "розділ: сума");

        if (failed == 0) {
            System.out.println("Усі перевірки пройдено (" + total + " перевірок).");
        } else {
            System.out.println("Не пройдено: " + failed + " з " + total + ".");
            System.exit(1);
        }
    }
}
