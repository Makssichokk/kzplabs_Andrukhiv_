package ua.lpnu.kzp.catalog.model;

/** Електронна книга: на каталожну ціну діє знижка 10 %. */
public final class ElectronicBook extends Book {
    public static final double DISCOUNT = 0.10;

    public ElectronicBook(String title, String author, int year, int pages, String genre,
            double price) {
        super(title, author, year, pages, genre, price);
    }

    @Override
    public String kind() {
        return "електронна";
    }

    @Override
    public double finalPrice() {
        return Math.round(price() * (1 - DISCOUNT) * 100.0) / 100.0;
    }
}
