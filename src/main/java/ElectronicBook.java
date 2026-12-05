/** Електронна книжка: вартість читання становить 80% ціни (навчальне правило, не тариф). */
public final class ElectronicBook extends Book {

    private static final double COEFFICIENT = 0.8;

    /**
     * @param title  назва
     * @param author автор
     * @param pages  кількість сторінок
     * @param price  ціна
     */
    public ElectronicBook(String title, String author, int pages, double price) {
        super(title, author, pages, price);
    }

    /**
     * @param title  назва
     * @param author автор
     * @param pages  кількість сторінок
     * @param price  ціна
     * @param year   рік видання або {@code null}
     * @param genre  жанр або {@code null}
     */
    public ElectronicBook(String title, String author, int pages, double price, Integer year, String genre) {
        super(title, author, pages, price, year, genre);
    }

    @Override
    public BookFormat getFormat() {
        return BookFormat.ELECTRONIC;
    }

    @Override
    public double readingCost() {
        return getPrice() * COEFFICIENT;
    }
}
