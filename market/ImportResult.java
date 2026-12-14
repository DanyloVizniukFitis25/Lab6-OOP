package shop;

import java.util.List;

public record ImportResult(int processed, List<Product> imported, List<String> errors) {
}
