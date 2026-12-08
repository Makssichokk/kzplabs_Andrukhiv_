package ua.lpnu.kzp.catalog.model;

/** Друкована книга: остаточна ціна дорівнює ціні в каталозі. */
public final class PrintedBook extends Book {
    public PrintedBook(String title, String author, int year, int pages, String genre,
            double price) {
        super(title, author, year, pages, genre, price);
    }

    @Override
    public String kind() {
        return "друкована";
    }

    @Override
    public double finalPrice() {
        return price();
    }
}
