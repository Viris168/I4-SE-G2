package edu.itc.shop.service;

import edu.itc.shop.domain.Money;
import edu.itc.shop.domain.Product;
import edu.itc.shop.repository.ProductRepository;
import edu.itc.shop.web.dto.CreateProduct;
import edu.itc.shop.web.dto.ProductDto;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Product use cases. Rules:
 * <ul>
 *   <li>create: the price is fetched from the price API first, then the product is saved with
 *       {@code createdAt = clock.instant()}; if the price API is down nothing is saved.</li>
 *   <li>get: an unknown id throws {@link ProductNotFoundException} ("Product 42 not found").</li>
 *   <li>search: a null or blank query lists all products, otherwise a case-insensitive name match.</li>
 *   <li>restock: adds {@code delta} (may be negative); a result below zero throws
 *       {@link InsufficientStockException} and leaves the stock unchanged.</li>
 * </ul>
 */
@Service
@Transactional
public class ProductService {

    private final ProductRepository repo;
    private final PriceClient prices;
    private final Clock clock;

    public ProductService(ProductRepository repo, PriceClient prices, Clock clock) {
        this.repo = Objects.requireNonNull(repo, "repo must not be null");
        this.prices = Objects.requireNonNull(prices, "prices must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public ProductDto create(CreateProduct request) {
        Money price = prices.currentPrice(request.sku());
        Product product = new Product(request.sku(), request.name(), toCents(price));
        product.markCreatedAt(clock.instant());
        return ProductDto.from(repo.save(product));
    }

    @Transactional(readOnly = true)
    public ProductDto get(Long id) {
        return ProductDto.from(find(id));
    }

    @Transactional(readOnly = true)
    public List<ProductDto> search(String query) {
        List<Product> found = (query == null || query.isBlank())
                ? repo.findAll()
                : repo.findByNameContainingIgnoreCase(query.trim());
        return found.stream().map(ProductDto::from).toList();
    }

    public ProductDto restock(Long id, int delta) {
        Product product = find(id);
        int newStock = product.stock() + delta;
        if (newStock < 0) {
            throw new InsufficientStockException(product.sku(), product.stock(), delta);
        }
        product.changeStock(newStock);
        return ProductDto.from(repo.save(product));
    }

    private Product find(Long id) {
        return repo.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    private static int toCents(Money money) {
        return money.amount().movePointRight(2).intValueExact();
    }
}
