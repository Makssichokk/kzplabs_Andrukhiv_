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

    @Override
    public BookFormat getFormat() {
        return BookFormat.PRINTED;
    }

    @Override
    public double readingCost() {
        return getPrice();
    }
}
