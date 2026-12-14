package shop;

public class Electronics extends Product {
    private static final long serialVersionUID = 4L;

    private int warrantyMonths;

    public Electronics(int id, String name, double price, int stock, int warrantyMonths) {
        super(id, name, price, stock);
        setWarrantyMonths(warrantyMonths);
    }

    public int getWarrantyMonths() {
        return warrantyMonths;
    }

    public void setWarrantyMonths(int warrantyMonths) {
        if (warrantyMonths < 0) {
            throw new InvalidInputException("гарантія", warrantyMonths, "Гарантія не може бути від'ємною");
        }
        this.warrantyMonths = warrantyMonths;
    }

    @Override
    public String getCategory() {
        return "Електроніка";
    }

    @Override
    public String getSpecificLabel() {
        return "Гарантія (міс.)";
    }

    @Override
    public String getSpecificValue() {
        return String.valueOf(warrantyMonths);
    }

    @Override
    public void setSpecificValue(String value) {
        setWarrantyMonths(Parsers.parseInt("гарантія", value));
    }

    @Override
    public double getDiscountRate() {
        return getPrice() >= 10000 ? 0.07 : 0.02;
    }

    @Override
    public double getShippingFee(int quantity) {
        return getPrice() >= 5000 ? 0 : 150;
    }

    @Override
    public String getSkuPrefix() {
        return "ELE";
    }
}
