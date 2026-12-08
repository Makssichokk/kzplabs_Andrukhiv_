package ua.lpnu.kzp.catalog.model;

/** Книга каталогу; підтипи по-різному обчислюють остаточну ціну. */
public abstract class Book {
    private final String title;
    private final String author;
    private final int year;
    private final int pages;
    private final String genre;
    private final double price;

    protected Book(String title, String author, int year, int pages, String genre,
            double price) {
        this.title = Rules.title(title);
        this.author = Rules.author(author);
        this.year = Rules.year(year);
        this.pages = Rules.pages(pages);
        this.genre = Rules.genre(genre);
        this.price = Rules.price(price);
    }

    public String title() {
        return title;
    }

    public String author() {
        return author;
    }

    public int year() {
        return year;
    }

    public int pages() {
        return pages;
    }

    public String genre() {
        return genre;
    }

    public double price() {
        return price;
    }

    /** Вид книги для звітів: «друкована» або «електронна». */
    public abstract String kind();

    /** Ціна після застосування правил підтипу. */
    public abstract double finalPrice();

    @Override
    public String toString() {
        return title + " — " + author + " (" + year + "), " + pages + " стор., " + kind();
    }
}
