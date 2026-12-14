package shop;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public final class DataStorage {
    private DataStorage() {
    }

    public static void save(ShopData data, Path path) throws StorageException {
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(path))) {
            out.writeObject(data);
        } catch (IOException e) {
            throw new StorageException(path, "Не вдалося зберегти дані", e);
        }
    }

    public static Optional<ShopData> load(Path path) throws StorageException {
        if (!Files.exists(path)) {
            return Optional.empty();
        }
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(path))) {
            return Optional.of((ShopData) in.readObject());
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            throw new StorageException(path, "Не вдалося прочитати дані", e);
        }
    }

    public static String readText(Path path) throws StorageException {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new StorageException(path, "Не вдалося прочитати файл", e);
        }
    }

    public static void writeInvoice(Invoice invoice, Path directory) throws StorageException {
        Path file = directory.resolve(String.format("invoice_%05d.txt", invoice.getNumber()));
        try {
            Files.createDirectories(directory);
            try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
                out.print(invoice.format());
                if (out.checkError()) {
                    throw new IOException("Помилка запису у файл");
                }
            }
        } catch (IOException e) {
            throw new StorageException(file, "Не вдалося записати рахунок", e);
        }
    }
}
