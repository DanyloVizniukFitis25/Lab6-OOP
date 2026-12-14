package shop;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class TextReports {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final int[] INVENTORY_WIDTHS = {8, 24, 12, 11, 6, 12};
    private static final boolean[] INVENTORY_RIGHT = {false, false, false, true, true, false};
    private static final int[] INVOICE_WIDTHS = {24, 5, 11, 7, 10, 12};
    private static final boolean[] INVOICE_RIGHT = {false, true, true, true, true, true};

    private TextReports() {
    }

    public static String padRight(String text, int width) {
        StringBuilder sb = new StringBuilder(fit(text, width));
        while (sb.length() < width) {
            sb.append(' ');
        }
        return sb.toString();
    }

    public static String padLeft(String text, int width) {
        StringBuilder sb = new StringBuilder(fit(text, width));
        while (sb.length() < width) {
            sb.insert(0, ' ');
        }
        return sb.toString();
    }

    public static String center(String text, int width) {
        StringBuilder sb = new StringBuilder(fit(text, width));
        int free = width - sb.length();
        sb.insert(0, " ".repeat(free / 2));
        sb.append(" ".repeat(free - free / 2));
        return sb.toString();
    }

    private static String fit(String text, int width) {
        if (text.length() <= width) {
            return text;
        }
        return new StringBuilder(text.substring(0, width - 1)).append('…').toString();
    }

    private static int tableWidth(int[] widths) {
        int sum = 1;
        for (int w : widths) {
            sum += w + 3;
        }
        return sum;
    }

    private static String border(int[] widths) {
        StringBuilder sb = new StringBuilder("+");
        for (int w : widths) {
            sb.append("-".repeat(w + 2)).append('+');
        }
        return sb.toString();
    }

    private static String row(String[] cells, int[] widths, boolean[] right) {
        StringBuilder sb = new StringBuilder("|");
        for (int i = 0; i < cells.length; i++) {
            sb.append(' ');
            sb.append(right[i] ? padLeft(cells[i], widths[i]) : padRight(cells[i], widths[i]));
            sb.append(" |");
        }
        return sb.toString();
    }

    private static String textLine(String text, int total) {
        return "| " + padRight(text, total - 4) + " |";
    }

    private static String amountLine(String label, double value, int total) {
        String amount = String.format("%.2f", value);
        StringBuilder sb = new StringBuilder("| ");
        sb.append(padRight(label, total - 4 - amount.length()));
        sb.append(amount);
        sb.append(" |");
        return sb.toString();
    }

    public static String inventoryTable(List<Product> products) {
        int total = tableWidth(INVENTORY_WIDTHS);
        String border = border(INVENTORY_WIDTHS);
        StringBuilder sb = new StringBuilder();
        sb.append(border).append('\n');
        sb.append(row(new String[]{"Артикул", "Назва", "Категорія", "Ціна", "К-сть", "Статус"},
                INVENTORY_WIDTHS, INVENTORY_RIGHT)).append('\n');
        sb.append(border).append('\n');
        int units = 0;
        for (Product p : products) {
            units += p.getStock();
            sb.append(row(new String[]{p.getSku(), p.getName(), p.getCategory(),
                    String.format("%.2f", p.getPrice()), String.valueOf(p.getStock()), p.getStatus().getLabel()},
                    INVENTORY_WIDTHS, INVENTORY_RIGHT)).append('\n');
        }
        sb.append(border).append('\n');
        sb.append(textLine("Усього позицій: " + products.size(), total)).append('\n');
        sb.append(textLine("Усього одиниць на складі: " + units, total)).append('\n');
        sb.append(amountLine("Вартість залишків:", GenericUtils.totalStockValue(products), total)).append('\n');
        sb.append(border);
        sb.insert(0, center("ТОВАРНИЙ ЗВІТ", total) + "\n" + "Сформовано: "
                + LocalDateTime.now().format(DATE_FORMAT) + "\n\n");
        return sb.toString();
    }

    public static String invoice(Invoice invoice) {
        int total = tableWidth(INVOICE_WIDTHS);
        String border = border(INVOICE_WIDTHS);
        StringBuilder sb = new StringBuilder();
        sb.append(border).append('\n');
        sb.append("|").append(center(String.format("РАХУНОК-ФАКТУРА №%05d", invoice.getNumber()), total - 2)).append("|\n");
        sb.append(border).append('\n');
        sb.append(textLine("Дата: " + invoice.getCreatedAt().format(DATE_FORMAT), total)).append('\n');
        sb.append(textLine("Покупець: " + invoice.getCustomerName(), total)).append('\n');
        sb.append(textLine("Email: " + invoice.getEmail(), total)).append('\n');
        sb.append(textLine("Телефон: " + invoice.getPhone(), total)).append('\n');
        sb.append(textLine("Статус: " + invoice.getStatus().getLabel(), total)).append('\n');
        sb.append(border).append('\n');
        sb.append(row(new String[]{"Товар", "К-сть", "Ціна", "Знижка", "Доставка", "Сума"},
                INVOICE_WIDTHS, INVOICE_RIGHT)).append('\n');
        sb.append(border).append('\n');
        for (InvoiceLine line : invoice.getLines()) {
            sb.append(row(new String[]{line.getName(), String.valueOf(line.getQuantity()),
                    String.format("%.2f", line.getUnitPrice()),
                    String.format("%.0f%%", line.getDiscountRate() * 100),
                    String.format("%.2f", line.getShipping()),
                    String.format("%.2f", line.getAmount())},
                    INVOICE_WIDTHS, INVOICE_RIGHT)).append('\n');
        }
        sb.append(border).append('\n');
        sb.append(amountLine("Сума без ПДВ (з доставкою):", invoice.getSubtotal(), total)).append('\n');
        sb.append(amountLine("ПДВ (20%):", invoice.getVat(), total)).append('\n');
        sb.append(amountLine("ДО СПЛАТИ:", invoice.getTotal(), total)).append('\n');
        sb.append(border).append('\n');
        return sb.toString();
    }
}
