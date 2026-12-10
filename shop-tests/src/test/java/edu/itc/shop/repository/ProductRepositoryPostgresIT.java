package edu.itc.shop.repository;

import static edu.itc.shop.testing.ProductBuilder.aProduct;
import static org.assertj.core.api.Assertions.assertThat;

import edu.itc.shop.domain.Product;
import edu.itc.shop.testing.Products;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("ProductRepository on real PostgreSQL (Testcontainers)")
class ProductRepositoryPostgresIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    ProductRepository repo;

    @Test
    @DisplayName("derived case-insensitive query runs on real PostgreSQL")
    void derivedQueryRunsOnRealPostgres() {
        repo.save(Products.keyboard());
        repo.save(Products.soldOutMouse());

        List<Product> found = repo.findByNameContainingIgnoreCase("KEYBOARD");

        assertThat(found).extracting(Product::sku).containsExactly("KB-01");
    }

    @Test
    @DisplayName("PostgreSQL native ILIKE query matches patterns case-insensitively")
    void postgresIlikeSearchByPattern() {
        repo.save(Products.keyboard());
        repo.save(aProduct().withSku("ST-01").withName("Straße Lamp").withPriceCents(2990).build());

        assertThat(repo.searchByPattern("%keyboard%"))
                .extracting(Product::sku)
                .containsExactly("KB-01");
        assertThat(repo.findByNameContainingIgnoreCase("ß"))
                .extracting(Product::sku)
                .containsExactly("ST-01");
    }
}
