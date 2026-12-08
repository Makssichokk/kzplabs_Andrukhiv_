/**
 * Допоміжне незмінне значення «кількість сторінок + ціна» для книжки.
 *
 * <p>Правила перевіряються в компактному конструкторі, тому об'єкт із хибними
 * значеннями створити неможливо.
 *
 * @param pages кількість сторінок, має бути більшою за 0
 * @param price ціна в гривнях, скінченне число, не менше 0
 */
public record PagePrice(int pages, double price) {

    /**
     * Перевіряє значення компонентів.
     *
     * @throws IllegalArgumentException якщо pages &lt;= 0, price &lt; 0, NaN або нескінченність
     */
    public PagePrice {
        if (pages <= 0) {
            throw new IllegalArgumentException("Кількість сторінок має бути більшою за 0.");
        }
        if (!Double.isFinite(price)) {
            throw new IllegalArgumentException("Ціна має бути скінченним числом.");
        }
        if (price < 0) {
            throw new IllegalArgumentException("Ціна не може бути від'ємною.");
        }
    }
}
