package edu.itc.shop.regression;

import static edu.itc.shop.testing.ProductBuilder.aProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import edu.itc.shop.domain.Product;
import edu.itc.shop.repository.ProductRepository;
import edu.itc.shop.service.PriceClient;
import edu.itc.shop.service.ProductService;
import edu.itc.shop.web.dto.ProductDto;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class Bug102SearchTrailingSpaceTest {

    @Mock ProductRepository repo;
    @Mock PriceClient prices;

    ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService(repo, prices, Clock.fixed(Instant.parse("2026-09-18T09:00:00Z"), ZoneOffset.UTC));
    }

    /**
     * Bug #102: "Searching 'keyboard ' with a trailing space returns nothing, although the product exists."
     * Cause: search passed the query to the repository without trimming it. Fixed in commit 3340b4a.
     */
    @Test
    void bug102_trailingSpaceStillFindsTheProduct() {
        Product keyboard = aProduct().withSku("KB-01").withName("Mechanical keyboard").build();
        when(repo.findByNameContainingIgnoreCase("keyboard")).thenReturn(List.of(keyboard));

        List<ProductDto> found = service.search("keyboard ");

        assertThat(found).extracting(ProductDto::sku).containsExactly("KB-01");
    }

    /** Bug #102, same cause on the other side: leading spaces are ignored too. */
    @Test
    void bug102_leadingSpaceStillFindsTheProduct() {
        Product keyboard = aProduct().withSku("KB-01").withName("Mechanical keyboard").build();
        when(repo.findByNameContainingIgnoreCase("keyboard")).thenReturn(List.of(keyboard));

        assertThat(service.search("  keyboard")).extracting(ProductDto::sku).containsExactly("KB-01");
    }
}
