package edu.itc.shop.repository;

import edu.itc.shop.domain.Product;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Products by id, with derived queries for search, price filter and SKU lookup. */
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByNameContainingIgnoreCase(String name);

    long countByPriceCentsLessThan(int priceCents);

    Optional<Product> findBySku(String sku);
}
