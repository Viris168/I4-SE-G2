package edu.itc.shop.regression;

import static edu.itc.shop.testing.ProductBuilder.aProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.itc.shop.domain.Product;
import edu.itc.shop.repository.ProductRepository;
import edu.itc.shop.service.InsufficientStockException;
import edu.itc.shop.service.PriceClient;
import edu.itc.shop.service.ProductService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class Bug101RestockBelowZeroTest {

    @Mock ProductRepository repo;
    @Mock PriceClient prices;

    ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService(repo, prices, Clock.fixed(Instant.parse("2026-09-18T09:00:00Z"), ZoneOffset.UTC));
    }

    /**
     * Bug #101: "Restocking with a negative delta larger than the stock leaves the stock negative."
     * Reported 2026-09-18 by support. Cause in the course starter: restock checked {@code <} instead of
     * {@code <=} on zero.
     */
    @Test
    void bug101_restockBelowZeroIsRejectedAndStockIsUnchanged() {
        Product p = aProduct().withId(1L).withStock(5).build();
        when(repo.findById(1L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.restock(1L, -6))
                .isInstanceOf(InsufficientStockException.class);
        assertThat(p.stock()).isEqualTo(5);
        verify(repo, never()).save(any());
    }

    /** Bug #101, boundary: emptying the stock exactly is allowed and saved. */
    @Test
    void bug101_restockDownToExactlyZeroIsAllowed() {
        Product p = aProduct().withId(1L).withStock(5).build();
        when(repo.findById(1L)).thenReturn(Optional.of(p));
        when(repo.save(p)).thenReturn(p);

        assertThat(service.restock(1L, -5).stock()).isZero();
        verify(repo).save(p);
    }
}
