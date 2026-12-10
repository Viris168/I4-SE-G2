package edu.itc.shop.testing;

import edu.itc.shop.domain.Product;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Test data builder for {@link Product}. Every default is valid, and the default SKU is unique,
 * so a test only states the fields it cares about:
 * {@code aProduct().withStock(5).build()}.
 */
public final class ProductBuilder {

    private Long id;
    private String sku = "SKU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    private String name = "Test Product";
    private int priceCents = 1000;
    private int stock = 10;

    private ProductBuilder() {
    }

    public static ProductBuilder aProduct() {
        return new ProductBuilder();
    }

    /** Only for unit tests with a mocked repository; JPA tests let the database assign the id. */
    public ProductBuilder withId(long id) {
        this.id = id;
        return this;
    }

    public ProductBuilder withSku(String sku) {
        this.sku = sku;
        return this;
    }

    public ProductBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public ProductBuilder withPriceCents(int priceCents) {
        this.priceCents = priceCents;
        return this;
    }

    public ProductBuilder withStock(int stock) {
        this.stock = stock;
        return this;
    }

    public Product build() {
        Product product = new Product(sku, name, priceCents, stock);
        if (id != null) {
            ReflectionTestUtils.setField(product, "id", id);
        }
        return product;
    }
}
