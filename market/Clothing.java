package shop;

public class Clothing extends Product {
    private static final long serialVersionUID = 4L;

    private String size;

    public Clothing(int id, String name, double price, int stock, String size) {
        super(id, name, price, stock);
        setSize(size);
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        if (size == null || size.isBlank()) {
            throw new InvalidInputException("розмір", size, "Розмір не може бути порожнім");
        }
        this.size = size.trim().toUpperCase();
    }

    @Override
    public String getCategory() {
        return "Одяг";
    }

    @Override
    public String getSpecificLabel() {
        return "Розмір";
    }

    @Override
    public String getSpecificValue() {
        return size;
    }

    @Override
    public void setSpecificValue(String value) {
        setSize(value);
    }

    @Override
    public double getDiscountRate() {
        return 0.10;
    }

    @Override
    public double getShippingFee(int quantity) {
        return 60 + 10 * (quantity - 1);
    }

    @Override
    public String getSkuPrefix() {
        return "CLO";
    }
}
