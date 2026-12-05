import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Ручна самоперевірка лабораторної №4: кожен потоковий запит порівнюється з еталонною цикловою
 * версією на одному наборі даних. Запускати з кореня проєкту (шляхи data/ і baseline/).
 */
public final class Lab04Check {

    private static int total;
    private static int failed;

    private Lab04Check() {
    }

    private static void check(boolean condition, String name) {
        total++;
        if (!condition) {
            failed++;
            System.out.println("ПОМИЛКА: " + name);
        }
    }

    private static boolean throwsIllegalArgument(Runnable action) {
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

    // ---- еталонні цикли ----

    private static List<Book> loopRecent(List<Book> books, int fromYear) {
        List<Book> result = new ArrayList<>();
        for (Book book : books) {
            if (book.getYear().isPresent() && book.getYear().getAsInt() >= fromYear) {
                result.add(book);
            }
        }
        return result;
    }

    private static List<String> loopTitles(List<Book> books) {
        List<String> result = new ArrayList<>();
        for (Book book : books) {
            result.add(book.getTitle());
        }
        return result;
    }

    private static Map<String, Long> loopCountByGenre(List<Book> books) {
        Map<String, Long> result = new TreeMap<>();
        for (Book book : books) {
            result.merge(book.getGenre(), 1L, Long::sum);
        }
        return result;
    }

    private static long[] loopStats(List<Book> books) {
        long count = 0;
        long sum = 0;
        long min = Long.MAX_VALUE;
        long max = Long.MIN_VALUE;
        for (Book book : books) {
            count++;
            sum += book.getPages();
            min = Math.min(min, book.getPages());
            max = Math.max(max, book.getPages());
        }
        return new long[] {count, sum, min, max};
    }

    private static List<Book> loopTop(List<Book> books, int n) {
        List<Book> copy = new ArrayList<>(books);
        Collections.sort(copy, Comparator.comparingInt(Book::getPages).reversed().thenComparing(Book::getTitle));
        return new ArrayList<>(copy.subList(0, Math.min(n, copy.size())));
    }

    private static Book loopFind(List<Book> books, String title) {
        for (Book book : books) {
            if (book.getTitle().equals(title)) {
                return book;
            }
        }
        return null;
    }

    private static List<String> titlesOf(List<Book> books) {
        return loopTitles(books);
    }

    public static void main(String[] args) throws IOException {
        List<String> lines = Files.readAllLines(Path.of("data/input-lab04.csv"), StandardCharsets.UTF_8);
        CatalogReport.LoadResult loaded = CatalogReport.load(lines);
        List<Book> books = loaded.books();
        List<Book> snapshot = new ArrayList<>(books);

        // Набір даних
        check(books.size() == 8, "8 коректних записів");
        check(loaded.errors().size() == 2, "2 хибні рядки");
        check("Рядок 9: Неправильний формат числових даних.".equals(loaded.errors().get(0)), "помилка рядка 9");
        check("Рядок 10: Неправильна кількість полів.".equals(loaded.errors().get(1)), "помилка рядка 10");

        // Запит 1: recent
        List<Book> recent = BookQueries.recent(books, 2020);
        check(recent.equals(loopRecent(books, 2020)), "recent = цикл");
        check(recent.size() == 5, "recent: 5 книжок");
        check(titlesOf(recent).contains("Intermezzo"), "recent: межа 2020 включена");
        check(!titlesOf(recent).contains("Лісова пісня"), "recent: невідомий рік пропущено");
        check(!titlesOf(recent).contains("Місто"), "recent: 2018 відсіяно");

        // Запит 2: titles
        List<String> titles = BookQueries.titles(books);
        check(titles.equals(loopTitles(books)), "titles = цикл");
        check(titles.size() == 8, "titles: 8 назв");
        check(titles.stream().filter("Кобзар"::equals).count() == 2, "titles: дублікат збережено");

        // Запит 3: countByGenre
        Map<String, Long> genres = BookQueries.countByGenre(books);
        check(genres.equals(loopCountByGenre(books)), "countByGenre = цикл");
        check(genres.get("Поезія") == 3L, "жанр Поезія = 3");
        check(genres.get("Роман") == 2L, "жанр Роман = 2");
        check(genres.get("Повість") == 2L, "жанр Повість = 2");
        check(genres.get(Book.UNKNOWN_GENRE) == 1L, "невідомий жанр = «Не вказано»");
        check(new ArrayList<>(genres.keySet()).equals(new ArrayList<>(new TreeMap<>(genres).keySet())),
                "стабільний порядок жанрів");

        // Запит 4: pageStatistics
        IntSummaryStatistics stats = BookQueries.pageStatistics(books);
        long[] expected = loopStats(books);
        check(stats.getCount() == expected[0] && stats.getSum() == expected[1]
                && stats.getMin() == expected[2] && stats.getMax() == expected[3], "pageStatistics = цикл");
        check(stats.getCount() == 8 && stats.getSum() == 2110, "кількість 8, сума 2110");
        check(stats.getMin() == 160 && stats.getMax() == 350, "мінімум 160, максимум 350");
        check(Math.abs(stats.getAverage() - 263.75) < 1e-9, "середнє 263.75");

        // Запит 5: top
        List<Book> top5 = BookQueries.top(books, 5);
        check(top5.equals(loopTop(books, 5)), "top(5) = цикл із сортуванням");
        check(titlesOf(top5).equals(List.of("Тигролови", "Місто", "Кобзар", "Кобзар", "Маруся Чурай")),
                "top(5): порядок");
        check(top5.get(2) == books.get(1) && top5.get(3) == books.get(2), "нічия: стабільний порядок рівних");
        check("Маруся Чурай".equals(top5.get(4).getTitle()), "другий критерій: Маруся Чурай перед Тіні");
        check(BookQueries.top(books, 0).isEmpty(), "top(0) порожній");
        check(BookQueries.top(books, 100).size() == 8, "завелике N дає всі книжки");
        check(BookQueries.top(books, 6).size() == 6 && BookQueries.top(books, 5).size() == 5, "усічення до N");
        check(throwsIllegalArgument(() -> BookQueries.top(books, -1)), "від'ємне N відхиляється");

        // Запит 6: findByTitle
        Optional<Book> kobzar = BookQueries.findByTitle(books, "Кобзар");
        check(kobzar.isPresent() && kobzar.get() == loopFind(books, "Кобзар"), "findByTitle = цикл");
        check(kobzar.isPresent() && kobzar.get() == books.get(1), "перший збіг (друкований Кобзар 2019)");
        check(BookQueries.findByTitle(books, "  Кобзар ").isPresent(), "крайові пробіли ігноруються");
        check(BookQueries.findByTitle(books, "Немає такої").isEmpty(), "відсутня назва: Optional.empty");
        check(BookQueries.findByTitle(books, null).isEmpty(), "null: Optional.empty");

        // Порожній вхід
        List<Book> none = List.of();
        check(BookQueries.recent(none, 2020).isEmpty(), "порожній: recent");
        check(BookQueries.titles(none).isEmpty(), "порожній: titles");
        check(BookQueries.countByGenre(none).isEmpty(), "порожній: countByGenre");
        check(BookQueries.pageStatistics(none).getCount() == 0, "порожній: статистика, count=0");
        check(BookQueries.top(none, 5).isEmpty(), "порожній: top");
        check(BookQueries.findByTitle(none, "Кобзар").isEmpty(), "порожній: findByTitle");
        check(CatalogMetrics.averagePages(none) == 0.0, "порожній: середнє 0.0");
        check(CatalogMetrics.mostExpensive(none).isEmpty(), "порожній: найдорожча відсутня");
        check(CatalogMetrics.totalPrice(none) == 0.0, "порожній: сума 0.0");
        String emptyQueries = CatalogReport.buildQueries(none, null);
        check(emptyQueries.contains("Статистика сторінок: немає даних"), "порожній: розділ запитів без граничних значень");
        check(!emptyQueries.contains("2147483647"), "порожній: Integer.MAX_VALUE не друкується");
        check(CatalogReport.build(CatalogReport.load(List.of())).contains("Дані для статистики відсутні."),
                "порожній: звіт");

        // Показники звіту: потоки дають ті самі значення, що й цикли
        double loopAvg = (double) expected[1] / expected[0];
        double loopTotal = 0;
        Book loopTop = null;
        for (Book book : books) {
            loopTotal += book.getPrice();
            if (loopTop == null || book.getPrice() > loopTop.getPrice()) {
                loopTop = book;
            }
        }
        check(Math.abs(CatalogMetrics.averagePages(books) - loopAvg) < 1e-9, "середнє: потік = цикл");
        check(Math.abs(CatalogMetrics.totalPrice(books) - loopTotal) < 1e-9, "сума: потік = цикл");
        check(CatalogMetrics.mostExpensive(books).orElseThrow() == loopTop, "найдорожча: потік = цикл");
        check("Тигролови".equals(loopTop.getTitle()), "найдорожча — Тигролови");

        // Незмінність
        check(books.equals(snapshot), "вхідна колекція після запитів не змінилася");
        boolean immutable = false;
        try {
            recent.add(books.get(0));
        } catch (UnsupportedOperationException e) {
            immutable = true;
        }
        check(immutable, "результат запиту незмінний");

        // Сумісність CSV
        Book old4 = BookFactory.fromCsv("Т;А;10;5");
        check(old4 instanceof PrintedBook && old4.getYear().isEmpty()
                && Book.UNKNOWN_GENRE.equals(old4.getGenre()), "4 поля: друкована, рік і жанр невідомі");
        check(BookFactory.fromCsv("Т;А;10;5;electronic") instanceof ElectronicBook, "5 полів: формат");
        Book six = BookFactory.fromCsv("Т;А;10;5;2021;Роман");
        check(six instanceof PrintedBook && six.getYear().getAsInt() == 2021 && "Роман".equals(six.getGenre()),
                "6 полів: рік і жанр");
        Book seven = BookFactory.fromCsv("Т;А;10;5;2021;Роман;electronic");
        check(seven instanceof ElectronicBook && seven.getYear().getAsInt() == 2021, "7 полів: рік, жанр, формат");
        check("Неправильна кількість полів.".equals(message(() -> BookFactory.fromCsv("Т;А;10;5;extra"))),
                "5 полів з хибним п'ятим: повідомлення як у лабораторній №2");
        check("Неправильна кількість полів.".equals(message(() -> BookFactory.fromCsv("Т;А;10;5;2021;Роман;printed;x"))),
                "8 полів");
        check("Невідомий формат книжки.".equals(message(() -> BookFactory.fromCsv("Т;А;10;5;2021;Роман;pdf"))),
                "7 полів з невідомим форматом");
        check(throwsIllegalArgument(() -> BookFactory.fromCsv("Т;А;10;5;999;Роман")), "рік 999 відхиляється");
        check(throwsIllegalArgument(() -> BookFactory.fromCsv("Т;А;10;5;2101;Роман")), "рік 2101 відхиляється");
        check(!throwsIllegalArgument(() -> BookFactory.fromCsv("Т;А;10;5;1000;Роман")), "рік 1000 допустимий");
        check(!throwsIllegalArgument(() -> BookFactory.fromCsv("Т;А;10;5;2100;Роман")), "рік 2100 допустимий");
        check("Жанр відсутній.".equals(message(() -> BookFactory.fromCsv("Т;А;10;5;2021;  "))), "порожній жанр");
        check("Неправильний формат числових даних.".equals(message(() -> BookFactory.fromCsv("Т;А;10;5;рік;Роман"))),
                "нечисловий рік");

        // Збережені звіти попередніх робіт
        String report = CatalogReport.build(CatalogReport.load(
                Files.readAllLines(Path.of("data/input.csv"), StandardCharsets.UTF_8)));
        check(report.equals(Files.readString(Path.of("baseline/lab02-report.txt"), StandardCharsets.UTF_8)),
                "звіт для input.csv збігається з еталоном лабораторної №2");
        String edge = CatalogReport.build(CatalogReport.load(
                Files.readAllLines(Path.of("data/edge-cases.csv"), StandardCharsets.UTF_8)));
        check(edge.equals(Files.readString(Path.of("baseline/lab02-edge-report.txt"), StandardCharsets.UTF_8)),
                "крайові випадки збігаються з еталоном лабораторної №2");
        CatalogReport.LoadResult lab03 = CatalogReport.load(
                Files.readAllLines(Path.of("data/input-lab03.csv"), StandardCharsets.UTF_8));
        String lab03Report = CatalogReport.build(lab03) + CatalogReport.buildReadingCosts(lab03.books());
        check(lab03Report.equals(Files.readString(Path.of("baseline/lab03-reading-costs-report.txt"),
                StandardCharsets.UTF_8)), "розділ вартості читання збігається з еталоном лабораторної №3");

        if (failed == 0) {
            System.out.println("Усі перевірки пройдено (" + total + " перевірок).");
        } else {
            System.out.println("Не пройдено: " + failed + " з " + total + ".");
            System.exit(1);
        }
    }
}
