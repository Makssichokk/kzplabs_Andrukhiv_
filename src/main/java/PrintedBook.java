/** Друкована книжка: вартість читання дорівнює повній ціні. */
public final class PrintedBook extends Book {

    /**
     * @param title  назва
     * @param author автор
     * @param pages  кількість сторінок
     * @param price  ціна
     */
    public PrintedBook(String title, String author, int pages, double price) {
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
    public PrintedBook(String title, String author, int pages, double price, Integer year, String genre) {
        super(title, author, pages, price, year, genre);
    }

    @Override
    public BookFormat getFormat() {
        return BookFormat.PRINTED;
    }

    @Override
    public double readingCost() {
        return getPrice();
    }
}
