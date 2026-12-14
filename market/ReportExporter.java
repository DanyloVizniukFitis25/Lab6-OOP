package shop;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class ReportExporter {
    private static final String ROW_FORMAT = "%-8s %-24s %-12s %10.2f %6d %-12s%n";
    private static final String HEADER_FORMAT = "%-8s %-24s %-12s %10s %6s %-12s%n";

    private ReportExporter() {
    }

    public static void writeInventory(List<Product> products, PrintWriter out) {
        String separator = "-".repeat(78);
        out.printf("%s%n", "ЗВІТ ПО СКЛАДУ ІНТЕРНЕТ-МАГАЗИНУ");
        out.printf("Сформовано: %s%n", LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")));
        out.println(separator);
        out.printf(HEADER_FORMAT, "Артикул", "Назва", "Категорія", "Ціна", "К-сть", "Статус");
        out.println(separator);
        int units = 0;
        for (Product p : products) {
            units += p.getStock();
            out.printf(ROW_FORMAT, p.getSku(), p.getName(), p.getCategory(), p.getPrice(), p.getStock(),
                    p.getStatus().getLabel());
        }
        out.println(separator);
        out.printf("Позицій: %d, одиниць на складі: %d%n", products.size(), units);
        out.printf("Вартість залишків: %.2f грн%n", GenericUtils.totalStockValue(products));
        out.flush();
    }

    public static void exportToConsoleAndFile(List<Product> products, Path file) throws StorageException {
        PrintWriter console = new PrintWriter(new OutputStreamWriter(System.out, StandardCharsets.UTF_8), true);
        writeInventory(products, console);
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            try (PrintWriter fileOut = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
                writeInventory(products, fileOut);
                if (fileOut.checkError()) {
                    throw new IOException("Помилка запису у файл");
                }
            }
        } catch (IOException e) {
            throw new StorageException(file, "Не вдалося записати звіт", e);
        }
    }
}
