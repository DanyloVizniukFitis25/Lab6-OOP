package shop;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.function.Supplier;
import java.util.regex.Matcher;

public class ConsoleUI {
    private static final int PAGE_SIZE = 5;
    private static final Path DATA_FILE = Path.of("shop_data.ser");
    private static final Path INVOICE_DIR = Path.of("invoices");

    private final Scanner scanner;
    private final ShopData data;
    private final Cart cart = new Cart();

    @FunctionalInterface
    private interface DemoAction {
        void run() throws Exception;
    }

    public ConsoleUI(Scanner scanner, ShopData data) {
        this.scanner = scanner;
        this.data = data;
    }

    public void run() {
        try {
            boolean running = true;
            while (running) {
                printMainMenu();
                int choice = readInt("Ваш вибір: ");
                try {
                    switch (choice) {
                        case 1 -> browse(() -> data.getCatalog().getAll());
                        case 2 -> searchProducts();
                        case 3 -> addProduct();
                        case 4 -> editProduct();
                        case 5 -> deleteProduct();
                        case 6 -> cartMenu();
                        case 7 -> showInvoices();
                        case 8 -> reportsMenu();
                        case 9 -> demonstrateCopying();
                        case 10 -> demonstrateExceptions();
                        case 11 -> demonstrateGenerics();
                        case 12 -> importProducts();
                        case 13 -> findBySku();
                        case 14 -> exportReport();
                        case 15 -> demonstrateValidation();
                        case 16 -> runBenchmark();
                        case 0 -> running = false;
                        default -> System.out.println("Невірний пункт меню");
                    }
                } catch (RuntimeException e) {
                    System.out.println("Непередбачена помилка: " + e);
                    AppLogger.error("Непередбачена помилка в меню", e);
                }
            }
        } finally {
            save();
            System.out.println("Дані збережено. До побачення!");
        }
    }

    private void printMainMenu() {
        System.out.println();
        System.out.println("===== ІНТЕРНЕТ-МАГАЗИН =====");
        System.out.println("1. Каталог товарів");
        System.out.println("2. Пошук і фільтр за ціною");
        System.out.println("3. Додати товар");
        System.out.println("4. Змінити товар");
        System.out.println("5. Видалити товар");
        System.out.println("6. Кошик");
        System.out.println("7. Історія рахунків і статуси");
        System.out.println("8. Звіти");
        System.out.println("9. Демонстрація поверхневого та глибокого копіювання");
        System.out.println("10. Демонстрація власних винятків");
        System.out.println("11. Демонстрація узагальнень, Optional і wildcard");
        System.out.println("12. Імпорт товарів із CSV");
        System.out.println("13. Пошук за артикулом");
        System.out.println("14. Експорт звіту (консоль і файл)");
        System.out.println("15. Демонстрація регулярних виразів");
        System.out.println("16. Бенчмарк конкатенації рядків");
        System.out.println("0. Вихід");
    }

    private void printHeader() {
        System.out.println(String.format("%-4s %-8s %-12s %-24s %10s %6s %-12s %s",
                "ID", "Артикул", "Категорія", "Назва", "Ціна", "К-сть", "Статус", "Деталі"));
        System.out.println("-".repeat(114));
    }

    private void reportError(Exception e) {
        System.out.println("Помилка: " + e.getMessage());
        AppLogger.error(e.getClass().getSimpleName(), e);
    }

    private void browse(Supplier<List<Product>> source) {
        int page = 1;
        while (true) {
            List<Product> items = source.get();
            if (items.isEmpty()) {
                System.out.println("Товарів не знайдено");
                return;
            }
            int total = Catalog.pageCount(items.size(), PAGE_SIZE);
            if (page > total) {
                page = total;
            }
            System.out.println();
            System.out.println("Сторінка " + page + " з " + total + " (товарів: " + items.size() + ")");
            printHeader();
            for (Product p : Catalog.page(items, page, PAGE_SIZE)) {
                System.out.println(p);
            }
            System.out.print("[n] наступна, [p] попередня, [число] перейти на сторінку, [a] додати в кошик, [q] назад: ");
            String cmd = scanner.hasNextLine() ? scanner.nextLine().trim().toLowerCase() : "q";
            if (cmd.equals("n")) {
                if (page < total) {
                    page++;
                } else {
                    System.out.println("Це остання сторінка");
                }
            } else if (cmd.equals("p")) {
                if (page > 1) {
                    page--;
                } else {
                    System.out.println("Це перша сторінка");
                }
            } else if (cmd.equals("a")) {
                addToCart();
            } else if (cmd.equals("q")) {
                return;
            } else {
                try {
                    int target = Parsers.parseInt("сторінка", cmd);
                    if (target >= 1 && target <= total) {
                        page = target;
                    } else {
                        System.out.println("Такої сторінки немає");
                    }
                } catch (InvalidInputException e) {
                    System.out.println("Невідома команда: " + cmd);
                }
            }
        }
    }

    private void searchProducts() {
        String text = readLine("Текст для пошуку (назва, категорія, автор; порожньо - без фільтра): ");
        String min = readLine("Мінімальна ціна (порожньо - без обмеження): ");
        String max = readLine("Максимальна ціна (порожньо - без обмеження): ");
        try {
            double minPrice = min.isBlank() ? 0 : Parsers.parseDouble("мінімальна ціна", min);
            double maxPrice = max.isBlank() ? Double.MAX_VALUE : Parsers.parseDouble("максимальна ціна", max);
            SearchCriteria criteria = new SearchCriteria(text, minPrice, maxPrice);
            browse(() -> data.getCatalog().search(criteria));
        } catch (InvalidInputException e) {
            reportError(e);
        }
    }

    private void addProduct() {
        System.out.println("Категорії: 1 - Електроніка, 2 - Одяг, 3 - Книги");
        int type = readInt("Оберіть категорію: ");
        try {
            String label = ProductFactory.specificLabel(type);
            String name = readLine("Назва: ");
            double price = readDouble("Ціна: ");
            int stock = readInt("Кількість на складі: ");
            String specific = readLine(label + ": ");
            Product product = ProductFactory.create(type, data.getCatalog().nextId(), name, price, stock, specific);
            data.getCatalog().add(product);
            save();
            System.out.println("Товар додано з ID " + product.getId());
        } catch (InvalidInputException e) {
            reportError(e);
        }
    }

    private void editProduct() {
        int id = readInt("ID товару для зміни: ");
        try {
            Product product = data.getCatalog().get(id);
            System.out.println("Поточні дані:");
            printHeader();
            System.out.println(product);
            System.out.println("Залиште поле порожнім, щоб не змінювати його");
            String name = readLine("Нова назва: ");
            if (!name.isBlank()) {
                product.setName(name);
            }
            String price = readLine("Нова ціна: ");
            if (!price.isBlank()) {
                product.setPrice(Parsers.parseDouble("ціна", price));
            }
            String stock = readLine("Нова кількість: ");
            if (!stock.isBlank()) {
                product.setStock(Parsers.parseInt("кількість", stock));
            }
            String specific = readLine("Нове значення (" + product.getSpecificLabel() + "): ");
            if (!specific.isBlank()) {
                product.setSpecificValue(specific);
            }
            save();
            System.out.println("Товар оновлено");
        } catch (EntityNotFoundException | InvalidInputException e) {
            reportError(e);
        }
    }

    private void deleteProduct() {
        int id = readInt("ID товару для видалення: ");
        data.getCatalog().remove(id).ifPresentOrElse(
                product -> {
                    cart.remove(id);
                    save();
                    System.out.println("Товар видалено: " + product.getName());
                },
                () -> System.out.println("Товар з ID " + id + " не знайдено"));
    }

    private void addToCart() {
        int id = readInt("ID товару: ");
        int qty = readInt("Кількість: ");
        try {
            Product product = data.getCatalog().get(id);
            cart.add(product, qty);
            System.out.println("Додано в кошик: " + product.getName());
        } catch (EntityNotFoundException | InsufficientStockException | InvalidInputException e) {
            reportError(e);
        }
    }

    private void cartMenu() {
        boolean back = false;
        while (!back) {
            showCart();
            System.out.println("1. Додати товар у кошик");
            System.out.println("2. Видалити товар з кошика");
            System.out.println("3. Очистити кошик");
            System.out.println("4. Оформити замовлення");
            System.out.println("0. Назад");
            int choice = readInt("Ваш вибір: ");
            switch (choice) {
                case 1 -> addToCart();
                case 2 -> {
                    int id = readInt("ID товару: ");
                    System.out.println(cart.remove(id) ? "Видалено з кошика" : "Товару немає в кошику");
                }
                case 3 -> {
                    cart.clear();
                    System.out.println("Кошик очищено");
                }
                case 4 -> checkout();
                case 0 -> back = true;
                default -> System.out.println("Невірний пункт меню");
            }
        }
    }

    private void showCart() {
        System.out.println();
        System.out.println("----- КОШИК -----");
        if (cart.isEmpty()) {
            System.out.println("Кошик порожній");
            return;
        }
        System.out.println(String.format("%-4s %-24s %5s %11s %10s %12s", "ID", "Назва", "К-сть", "Ціна", "Доставка", "Сума"));
        for (CartItem item : cart.getItems()) {
            Product p = item.getProduct();
            System.out.println(String.format("%-4d %-24s %5d %11.2f %10.2f %12.2f",
                    p.getId(), p.getName(), item.getQuantity(), item.getUnitPrice(), item.getShipping(), item.getSubtotal()));
        }
        System.out.println(String.format("Разом без ПДВ (зі знижками та доставкою): %.2f", cart.getTotal()));
    }

    private void checkout() {
        if (cart.isEmpty()) {
            System.out.println("Кошик порожній");
            return;
        }
        List<CartItem> reduced = new ArrayList<>();
        try {
            String customer = readValidated(Validator.CUSTOMER_NAME, "Ім'я та прізвище покупця: ");
            String email = readValidated(Validator.EMAIL, "Email: ");
            String phone = Validator.canonicalPhone(readValidated(Validator.PHONE, "Телефон: "));
            List<InvoiceLine> lines = new ArrayList<>();
            for (CartItem item : cart.getItems()) {
                Product p = item.getProduct();
                p.reduceStock(item.getQuantity());
                reduced.add(item);
                lines.add(new InvoiceLine(p.getId(), p.getName(), item.getQuantity(),
                        p.getPrice(), p.getDiscountRate(), p.getShippingFee(item.getQuantity())));
            }
            Invoice invoice = new Invoice(data.nextInvoiceNumber(), customer, email, phone, lines);
            data.getInvoices().save(invoice);
            cart.clear();
            save();
            writeInvoiceFile(invoice);
            System.out.println();
            System.out.println(invoice.format());
        } catch (InsufficientStockException e) {
            for (CartItem item : reduced) {
                Product p = item.getProduct();
                p.setStock(p.getStock() + item.getQuantity());
            }
            reportError(e);
            System.out.println("Замовлення не оформлено, залишки відновлено");
        } catch (InvalidInputException e) {
            reportError(e);
        }
    }

    private void showInvoices() {
        Repository<Invoice, Integer> invoices = data.getInvoices();
        if (invoices.isEmpty()) {
            System.out.println("Рахунків ще немає");
            return;
        }
        invoices.findAll().forEach(System.out::println);
        int number = readInt("Номер рахунку для перегляду (0 - назад): ");
        invoices.findById(number).ifPresentOrElse(
                invoice -> {
                    System.out.println(invoice.format());
                    changeInvoiceStatus(invoice);
                },
                () -> {
                    if (number != 0) {
                        System.out.println("Рахунок №" + number + " не знайдено");
                    }
                });
    }

    private void changeInvoiceStatus(Invoice invoice) {
        List<OrderStatus> next = invoice.getStatus().nextStatuses();
        if (next.isEmpty()) {
            System.out.println("Статус \"" + invoice.getStatus().getLabel() + "\" є кінцевим");
            return;
        }
        System.out.println("Можна змінити статус на:");
        for (int i = 0; i < next.size(); i++) {
            System.out.println((i + 1) + ". " + next.get(i).getLabel());
        }
        int choice = readInt("Новий статус (0 - без змін): ");
        if (choice < 1 || choice > next.size()) {
            return;
        }
        OrderStatus target = next.get(choice - 1);
        try {
            invoice.changeStatus(target);
            if (target == OrderStatus.CANCELLED) {
                restock(invoice);
            }
            save();
            writeInvoiceFile(invoice);
            System.out.println("Статус змінено: " + invoice);
        } catch (InvalidStatusTransitionException e) {
            reportError(e);
        }
    }

    private void restock(Invoice invoice) {
        for (InvoiceLine line : invoice.getLines()) {
            data.getCatalog().find(line.getProductId()).ifPresentOrElse(
                    product -> product.setStock(product.getStock() + line.getQuantity()),
                    () -> AppLogger.error("Товар ID " + line.getProductId()
                            + " видалено з каталогу, залишок не відновлено", null));
        }
        System.out.println("Товари з рахунку повернено на склад");
    }

    private void reportsMenu() {
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("----- ЗВІТИ -----");
            System.out.println("1. Інвентаризація (по типах товарів)");
            System.out.println("2. Звіт про продажі");
            System.out.println("3. Табличний звіт по складу");
            System.out.println("0. Назад");
            int choice = readInt("Ваш вибір: ");
            switch (choice) {
                case 1 -> inventoryReport();
                case 2 -> salesReport();
                case 3 -> System.out.println(TextReports.inventoryTable(data.getCatalog().getAll()));
                case 0 -> back = true;
                default -> System.out.println("Невірний пункт меню");
            }
        }
    }

    private void inventoryReport() {
        List<Product> all = data.getCatalog().getAll();
        if (all.isEmpty()) {
            System.out.println("Каталог порожній");
            return;
        }
        System.out.println();
        System.out.println("--- Товари ---");
        for (String line : ReportService.inventoryLines(all)) {
            System.out.println(line);
        }
        System.out.println();
        System.out.println("--- За категоріями ---");
        for (CategoryReport report : ReportService.byCategory(all)) {
            System.out.println(report.format());
        }
        GenericUtils.mostExpensive(all).ifPresent(p ->
                System.out.println("Найдорожчий товар: " + p.getName() + " (" + p.getPrice() + ")"));
    }

    private void salesReport() {
        System.out.println();
        System.out.println("--- Рахунки за статусами ---");
        List<Invoice> invoices = data.getInvoices().findAll();
        for (OrderStatus status : OrderStatus.values()) {
            int count = 0;
            for (Invoice inv : invoices) {
                if (inv.getStatus() == status) {
                    count++;
                }
            }
            System.out.println(String.format("%-12s %d", status.getLabel(), count));
        }
        SalesSummary summary = ReportService.salesSummary(invoices);
        System.out.println();
        System.out.println("--- Продажі (оплачені, відправлені, доставлені) ---");
        System.out.println(summary);
        System.out.println(String.format("Середній рахунок: %.2f", summary.averageInvoice()));
    }

    private void demonstrateCopying() {
        Optional<Product> found = data.getCatalog().findFirst(p -> p.getStock() >= 3);
        if (found.isEmpty()) {
            System.out.println("Для демонстрації потрібен товар із залишком щонайменше 3 шт.");
            return;
        }
        Product product = found.get();
        try {
            Cart original = new Cart();
            original.add(product, 1);
            Cart shallow = original.shallowCopy();
            Cart deep = original.deepCopy();
            System.out.println();
            System.out.println("Створено кошик із товаром \"" + product.getName() + "\" (1 шт.) та дві копії.");
            printCartState("Початковий стан", original, shallow, deep);
            original.add(product, 1);
            System.out.println();
            System.out.println("Зміна оригіналу: кількість товару збільшено на 1");
            printCartState("Після зміни кількості", original, shallow, deep);
            CartItem o = original.getItems().get(0);
            CartItem s = shallow.getItems().get(0);
            CartItem d = deep.getItems().get(0);
            System.out.println("Той самий об'єкт CartItem в оригіналі й поверхневій копії: " + (o == s));
            System.out.println("Той самий об'єкт CartItem в оригіналі й глибокій копії:    " + (o == d));
            original.clear();
            System.out.println();
            System.out.println("Очищення оригіналу: позицій в оригіналі " + original.getItems().size()
                    + ", у поверхневій копії " + shallow.getItems().size()
                    + ", у глибокій копії " + deep.getItems().size());
            System.out.println("Контейнер (Map) копіюється в обох випадках, різниця лише в позиціях CartItem.");
        } catch (InsufficientStockException e) {
            reportError(e);
        }
    }

    private void printCartState(String title, Cart original, Cart shallow, Cart deep) {
        System.out.println(title + ":");
        System.out.println("  оригінал:           " + original.getItems());
        System.out.println("  поверхнева копія:   " + shallow.getItems());
        System.out.println("  глибока копія:      " + deep.getItems());
    }

    private void demonstrateExceptions() {
        System.out.println();
        System.out.println("===== ДЕМОНСТРАЦІЯ ВЛАСНИХ ВИНЯТКІВ =====");
        demo("1. EntityNotFoundException: товар з неіснуючим ID", () -> data.getCatalog().get(9999));
        demo("2. EntityNotFoundException: рахунок з неіснуючим номером", () -> data.getInvoices().getById(777));
        demo("3. InsufficientStockException: замовлення 100000 шт. товару", () -> {
            Product first = data.getCatalog().getAll().stream().findFirst()
                    .orElseThrow(() -> new EntityNotFoundException("Товар", "перший"));
            new Cart().add(first, 100000);
        });
        demo("4. InvalidInputException: від'ємна ціна", () -> ProductFactory.create(2, -1, "Шапка", -10, 1, "M"));
        demo("5. InvalidInputException: текст замість числа", () -> Parsers.parseInt("кількість", "abc"));
        demo("6. InvalidStatusTransitionException: зі статусу \"Новий\" одразу в \"Доставлено\"", () ->
                new Invoice(0, "Демо Користувач", "demo@example.com", "+380000000000", List.of()).changeStatus(OrderStatus.DELIVERED));
        demo("7. StorageException: запис у неіснуючий каталог", () ->
                DataStorage.save(data, Path.of("catalog-that-does-not-exist", "data.ser")));
        demoCorruptedFile();
    }

    private void demo(String title, DemoAction action) {
        System.out.println();
        System.out.println(">>> " + title);
        try {
            action.run();
            System.out.println("Виняток не виник");
        } catch (Exception e) {
            System.out.println("Перехоплено " + e.getClass().getSimpleName() + ": " + e.getMessage());
            printDetails(e);
            AppLogger.error(title, e);
        } finally {
            System.out.println("(finally) сценарій завершено");
        }
    }

    private void printDetails(Exception e) {
        if (e instanceof EntityNotFoundException n) {
            System.out.println("  Деталі: сутність = " + n.getEntityName() + ", id = " + n.getEntityId());
        } else if (e instanceof InsufficientStockException s) {
            System.out.println("  Деталі: товар ID " + s.getProductId() + ", потрібно " + s.getRequested()
                    + ", доступно " + s.getAvailable());
        } else if (e instanceof InvalidInputException i) {
            System.out.println("  Деталі: поле = " + i.getField() + ", значення = " + i.getValue());
        } else if (e instanceof InvalidStatusTransitionException t) {
            System.out.println("  Деталі: з " + t.getFrom() + " у " + t.getTo());
        } else if (e instanceof StorageException st) {
            System.out.println("  Деталі: файл = " + st.getPath());
        }
    }

    private void demoCorruptedFile() {
        System.out.println();
        System.out.println(">>> 8. StorageException: читання пошкодженого файлу даних");
        Path temp = null;
        try {
            temp = Files.createTempFile("shop-demo", ".ser");
            Files.writeString(temp, "це не серіалізовані дані");
            DataStorage.load(temp);
            System.out.println("Виняток не виник");
        } catch (StorageException e) {
            System.out.println("Перехоплено " + e.getClass().getSimpleName() + ": " + e.getMessage());
            printDetails(e);
            AppLogger.error("Пошкоджений файл даних", e);
        } catch (IOException e) {
            reportError(e);
        } finally {
            System.out.println("(finally) видалення тимчасового файлу");
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException e) {
                    AppLogger.error("Не вдалося видалити тимчасовий файл", e);
                }
            }
        }
    }

    private void demonstrateGenerics() {
        System.out.println();
        System.out.println("===== УЗАГАЛЬНЕНІ РЕПОЗИТОРІЇ ТА Optional =====");
        Repository<Product, Integer> products = data.getCatalog().getRepository();
        Repository<Invoice, Integer> invoices = data.getInvoices();
        System.out.println("Repository<Product, Integer>: " + products.count() + " шт.");
        System.out.println("Repository<Invoice, Integer>: " + invoices.count() + " шт.");
        System.out.println("findById(1) -> " + products.findById(1).map(Product::getName).orElse("не знайдено"));
        System.out.println("findById(9999) -> " + products.findById(9999).map(Product::getName).orElse("не знайдено"));
        System.out.println("Рахунок №1 -> " + invoices.findById(1).map(Invoice::toString).orElse("відсутній"));
        invoices.findById(999).ifPresentOrElse(
                inv -> System.out.println("Знайдено " + inv),
                () -> System.out.println("Рахунок №999 відсутній, ifPresentOrElse виконав альтернативну гілку"));
        try {
            Product p = products.getById(2);
            System.out.println("getById(2) -> " + p.getName());
        } catch (EntityNotFoundException e) {
            reportError(e);
        }

        List<Electronics> electronics = new ArrayList<>();
        List<Clothing> clothing = new ArrayList<>();
        List<Book> books = new ArrayList<>();
        for (Product p : products.findAll()) {
            if (p instanceof Electronics e) {
                electronics.add(e);
            } else if (p instanceof Clothing c) {
                clothing.add(c);
            } else if (p instanceof Book b) {
                books.add(b);
            }
        }

        System.out.println();
        System.out.println("===== WILDCARD: ? extends Product =====");
        System.out.println(String.format("Вартість залишків електроніки: %.2f", GenericUtils.totalStockValue(electronics)));
        System.out.println(String.format("Вартість залишків одягу:       %.2f", GenericUtils.totalStockValue(clothing)));
        System.out.println(String.format("Вартість залишків книг:        %.2f", GenericUtils.totalStockValue(books)));
        System.out.println("Найдорожча електроніка: "
                + GenericUtils.mostExpensive(electronics).map(Electronics::getName).orElse("немає"));
        System.out.println("Найдорожчий одяг: "
                + GenericUtils.mostExpensive(clothing).map(c -> c.getName() + " (розмір " + c.getSize() + ")").orElse("немає"));
        System.out.println("Найдорожча книга: "
                + GenericUtils.mostExpensive(books).map(b -> b.getName() + " (" + b.getAuthor() + ")").orElse("немає"));
        System.out.println("Найдорожчий товар серед порожнього списку: "
                + GenericUtils.mostExpensive(new ArrayList<Book>()).map(Book::getName).orElse("немає"));

        GenericUtils.sortByPrice(electronics);
        System.out.println("Електроніка за зростанням ціни:");
        for (Electronics e : electronics) {
            System.out.println("  " + e.getName() + " - " + e.getPrice());
        }

        System.out.println();
        System.out.println("===== WILDCARD: ? super T =====");
        List<Product> expensive = new ArrayList<>();
        List<Object> mixed = new ArrayList<>();
        int fromElectronics = GenericUtils.copyMatching(electronics, expensive, p -> p.getPrice() > 10000);
        int fromClothing = GenericUtils.copyMatching(clothing, expensive, c -> c.getPrice() > 1000);
        int fromBooks = GenericUtils.copyMatching(books, mixed, b -> b.getPrice() < 300);
        System.out.println("У List<Product> скопійовано: електроніка " + fromElectronics + ", одяг " + fromClothing);
        expensive.forEach(p -> System.out.println("  " + p.getName()));
        System.out.println("У List<Object> скопійовано книг: " + fromBooks);
        mixed.forEach(o -> System.out.println("  " + o.getClass().getSimpleName() + ": " + ((Product) o).getName()));
    }

    private void importProducts() {
        String path = readLine("Шлях до CSV-файлу (порожньо - вбудований приклад): ");
        String text;
        try {
            text = path.isBlank() ? ProductImporter.SAMPLE : DataStorage.readText(Path.of(path.trim()));
        } catch (StorageException e) {
            reportError(e);
            return;
        } catch (InvalidPathException e) {
            reportError(new InvalidInputException("шлях", path, "Некоректний шлях до файлу: " + path));
            return;
        }
        if (path.isBlank()) {
            System.out.println("Використано вбудований приклад:");
            System.out.println(text);
        }
        ImportResult result = ProductImporter.parse(text, data.getCatalog());
        System.out.println("Оброблено рядків: " + result.processed()
                + ", імпортовано: " + result.imported().size()
                + ", з помилками: " + result.errors().size());
        if (!result.imported().isEmpty()) {
            System.out.println("Імпортовані товари:");
            printHeader();
            result.imported().forEach(System.out::println);
            save();
        }
        for (String error : result.errors()) {
            System.out.println("Помилка: " + error);
            AppLogger.error("Імпорт CSV: " + error, null);
        }
    }

    private void findBySku() {
        String raw = readLine("Артикул (наприклад ELE-0001): ");
        try {
            String sku = Validator.SKU.require(raw);
            Matcher matcher = Validator.SKU.matcher(sku);
            if (matcher.matches()) {
                System.out.println("Префікс категорії: " + matcher.group(1) + ", номер: " + Integer.parseInt(matcher.group(2)));
            }
            data.getCatalog().findBySku(sku).ifPresentOrElse(
                    product -> {
                        printHeader();
                        System.out.println(product);
                    },
                    () -> System.out.println("Товар з артикулом " + sku + " не знайдено"));
        } catch (InvalidInputException e) {
            reportError(e);
        }
    }

    private void exportReport() {
        Path file = Path.of("reports", "inventory_report.txt");
        try {
            ReportExporter.exportToConsoleAndFile(data.getCatalog().getAll(), file);
            System.out.println();
            System.out.println("Звіт також збережено у файл: " + file);
        } catch (StorageException e) {
            reportError(e);
        }
    }

    private void demonstrateValidation() {
        System.out.println();
        System.out.println("===== ДЕМОНСТРАЦІЯ РЕГУЛЯРНИХ ВИРАЗІВ =====");
        validationCase(Validator.EMAIL, "ivan.petrenko@example.com", "olena_k+shop@mail.ua",
                "ivan@@example.com", "no-at-sign.com", "user@domain");
        validationCase(Validator.PHONE, "+380501234567", "0671234567", "+38 (050) 123-45-67",
                "12345", "+3805012345");
        validationCase(Validator.SKU, "ELE-0001", "bok-0007", "XYZ-0001", "ELE-1", "CLO0003");
        validationCase(Validator.CUSTOMER_NAME, "Іван Петренко", "Марія Коваль-Шевченко",
                "іван петренко", "Ivan", "Іван 123");
        validationCase(Validator.PRICE, "8999,50", "450", "-5", "12.345", "abc");
    }

    private void validationCase(Validator validator, String... inputs) {
        System.out.println();
        System.out.println(validator.getLabel() + ": " + validator.getRegex());
        System.out.println("  Логіка: " + validator.getExplanation());
        for (String input : inputs) {
            boolean valid = validator.isValid(input);
            String normalized = validator.normalize(input);
            String note = valid && !normalized.equals(input) ? " (нормалізовано: " + normalized + ")" : "";
            System.out.println(String.format("  %-28s -> %s%s", "\"" + input + "\"",
                    valid ? "КОРЕКТНО" : "НЕКОРЕКТНО", note));
        }
    }

    private void runBenchmark() {
        String text = readLine("Кількість ітерацій (порожньо - 100000, максимум 500000): ");
        try {
            int iterations = text.isBlank() ? 100000 : Parsers.parseInt("ітерації", text);
            if (iterations <= 0 || iterations > 500000) {
                throw new InvalidInputException("ітерації", iterations, "Кількість ітерацій має бути від 1 до 500000");
            }
            System.out.println("Виконується тест, зачекайте...");
            List<BenchmarkResult> results = StringBenchmark.run(iterations);
            System.out.println();
            System.out.println(String.format("%-16s %12s %14s %12s", "Спосіб", "Ітерацій", "Час, мс", "Довжина"));
            System.out.println("-".repeat(58));
            for (BenchmarkResult r : results) {
                System.out.println(String.format("%-16s %12d %14.2f %12d", r.method(), r.iterations(), r.millis(), r.length()));
            }
            System.out.println();
            System.out.println(StringBenchmark.conclusion(results));
        } catch (InvalidInputException e) {
            reportError(e);
        }
    }

    private String readValidated(Validator validator, String prompt) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            String value = readLine(prompt);
            if (validator.isValid(value)) {
                return validator.normalize(value);
            }
            System.out.println("Некоректне значення. Очікується: " + validator.getExplanation());
        }
        throw new InvalidInputException(validator.getLabel(), "",
                "Забагато невдалих спроб введення поля \"" + validator.getLabel() + "\"");
    }

    private void writeInvoiceFile(Invoice invoice) {
        try {
            DataStorage.writeInvoice(invoice, INVOICE_DIR);
        } catch (StorageException e) {
            reportError(e);
        }
    }

    private void save() {
        try {
            DataStorage.save(data, DATA_FILE);
        } catch (StorageException e) {
            reportError(e);
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.hasNextLine() ? scanner.nextLine() : "";
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                return 0;
            }
            try {
                return Parsers.parseInt("число", scanner.nextLine());
            } catch (InvalidInputException e) {
                System.out.println("Введіть ціле число");
            }
        }
    }

    private double readDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                return 0;
            }
            try {
                return Parsers.parseDouble("число", scanner.nextLine());
            } catch (InvalidInputException e) {
                System.out.println("Введіть число");
            }
        }
    }
}
