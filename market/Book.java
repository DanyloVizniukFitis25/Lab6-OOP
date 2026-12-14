package shop;

public class Book extends Product {
    private static final long serialVersionUID = 4L;

    private String author;

    public Book(int id, String name, double price, int stock, String author) {
        super(id, name, price, stock);
        setAuthor(author);
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        if (author == null || author.isBlank()) {
            throw new InvalidInputException("автор", author, "Автор не може бути порожнім");
        }
        this.author = author.trim();
    }

    @Override
    public String getCategory() {
        return "Книги";
    }

    @Override
    public String getSpecificLabel() {
        return "Автор";
    }

    @Override
    public String getSpecificValue() {
        return author;
    }

    @Override
    public void setSpecificValue(String value) {
        setAuthor(value);
    }

    @Override
    public double getDiscountRate() {
        return 0;
    }

    @Override
    public double getShippingFee(int quantity) {
        return quantity >= 3 ? 0 : 35;
    }

    @Override
    public String getSkuPrefix() {
        return "BOK";
    }
}
