package shop;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Invoice implements Serializable, Identifiable<Integer> {
    private static final long serialVersionUID = 4L;
    private static final double VAT_RATE = 0.20;

    private final int number;
    private final String customerName;
    private final String email;
    private final String phone;
    private final LocalDateTime createdAt;
    private final List<InvoiceLine> lines;
    private OrderStatus status = OrderStatus.NEW;

    public Invoice(int number, String customerName, String email, String phone, List<InvoiceLine> lines) {
        this.number = number;
        this.customerName = customerName;
        this.email = email;
        this.phone = phone;
        this.createdAt = LocalDateTime.now();
        this.lines = new ArrayList<>(lines);
    }

    public int getNumber() {
        return number;
    }

    @Override
    public Integer getId() {
        return number;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public List<InvoiceLine> getLines() {
        return Collections.unmodifiableList(lines);
    }

    public void changeStatus(OrderStatus next) throws InvalidStatusTransitionException {
        if (!status.canTransitionTo(next)) {
            throw new InvalidStatusTransitionException(status, next);
        }
        status = next;
    }

    public int getUnits() {
        int sum = 0;
        for (InvoiceLine line : lines) {
            sum += line.getQuantity();
        }
        return sum;
    }

    public double getSubtotal() {
        double sum = 0;
        for (InvoiceLine line : lines) {
            sum += line.getAmount();
        }
        return sum;
    }

    public double getVat() {
        return getSubtotal() * VAT_RATE;
    }

    public double getTotal() {
        return getSubtotal() + getVat();
    }

    public String format() {
        return TextReports.invoice(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        return number == ((Invoice) o).number;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(number);
    }

    @Override
    public String toString() {
        return String.format("Рахунок №%05d [%s] %s, %.2f грн", number, status.getLabel(), customerName, getTotal());
    }
}
