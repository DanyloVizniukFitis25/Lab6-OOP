package shop;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public class Catalog implements Serializable {
    private static final long serialVersionUID = 4L;

    private final Repository<Product, Integer> products = new Repository<>("Товар");
    private int nextId = 1;

    public int nextId() {
        return nextId++;
    }

    public int peekNextId() {
        return nextId;
    }

    public void register(Product product) {
        products.save(product);
        nextId = Math.max(nextId, product.getId() + 1);
    }

    public Optional<Product> findBySku(String sku) {
        return products.findFirst(p -> p.getSku().equals(sku));
    }

    public Repository<Product, Integer> getRepository() {
        return products;
    }

    public void add(Product product) {
        products.save(product);
    }

    public Optional<Product> find(int id) {
        return products.findById(id);
    }

    public Product get(int id) throws EntityNotFoundException {
        return products.getById(id);
    }

    public Optional<Product> findFirst(Predicate<? super Product> filter) {
        return products.findFirst(filter);
    }

    public Optional<Product> remove(int id) {
        return products.deleteById(id);
    }

    public int size() {
        return products.count();
    }

    public List<Product> getAll() {
        return products.findAll();
    }

    public int totalPages(int pageSize) {
        return pageCount(products.count(), pageSize);
    }

    public List<Product> getPage(int page, int pageSize) {
        return page(getAll(), page, pageSize);
    }

    public List<Product> search(SearchCriteria criteria) {
        return products.findAll(criteria::matches);
    }

    public static int pageCount(int total, int pageSize) {
        return Math.max(1, (int) Math.ceil(total / (double) pageSize));
    }

    public static List<Product> page(List<Product> list, int page, int pageSize) {
        int from = Math.max(0, (page - 1) * pageSize);
        if (from >= list.size()) {
            return new ArrayList<>();
        }
        int to = Math.min(list.size(), from + pageSize);
        return new ArrayList<>(list.subList(from, to));
    }
}
