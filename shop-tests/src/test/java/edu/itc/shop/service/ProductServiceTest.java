package edu.itc.shop.service;

import static edu.itc.shop.testing.ProductBuilder.aProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import edu.itc.shop.domain.Money;
import edu.itc.shop.domain.Product;
import edu.itc.shop.repository.ProductRepository;
import edu.itc.shop.testing.Products;
import edu.itc.shop.web.dto.CreateProduct;
import edu.itc.shop.web.dto.ProductDto;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** ProductService as a unit: the repository and the price API are mocks, time is a fixed Clock. */
@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService")
class ProductServiceTest {

    @Mock ProductRepository repo;
    @Mock PriceClient prices;
    @Captor ArgumentCaptor<Product> savedProduct;

    final Clock clock = Clock.fixed(Instant.parse("2026-09-25T10:00:00Z"), ZoneOffset.UTC);
    ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService(repo, prices, clock);
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("fetches the price, then saves the product with that price and the creation time")
        void createFetchesThePriceThenSavesTheProduct() {
            when(prices.currentPrice("KB-01")).thenReturn(Money.of("49.90"));
            when(repo.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

            ProductDto dto = service.create(new CreateProduct("KB-01", "Mechanical Keyboard"));

            verify(repo).save(savedProduct.capture());
            Product saved = savedProduct.getValue();
            assertThat(saved.sku()).isEqualTo("KB-01");
            assertThat(saved.priceCents()).isEqualTo(4990);
            assertThat(saved.createdAt()).isEqualTo(clock.instant());

            InOrder order = inOrder(prices, repo);
            order.verify(prices).currentPrice("KB-01");
            order.verify(repo).save(any(Product.class));

            assertThat(dto.priceCents()).isEqualTo(4990);
        }

        @Test
        @DisplayName("saves nothing when the price API is down")
        void createDoesNotSaveWhenThePriceApiIsDown() {
            when(prices.currentPrice("KB-01")).thenThrow(new PriceUnavailableException("503"));

            assertThatThrownBy(() -> service.create(new CreateProduct("KB-01", "Mechanical Keyboard")))
                    .isInstanceOf(PriceUnavailableException.class)
                    .hasMessage("503");
            verify(repo, never()).save(any());
        }
    }

    @Nested
    @DisplayName("get")
    class Get {

        @Test
        @DisplayName("returns an existing product as a DTO")
        void getReturnsExistingProduct() {
            when(repo.findById(1L)).thenReturn(Optional.of(aProduct().withId(1L).withSku("KB-01").build()));
            when(prices.currentPrice("KB-01")).thenReturn(Money.of("49.90"));   // strict-stubs demo: never used

            ProductDto dto = service.get(1L);

            assertThat(dto.id()).isEqualTo(1L);
            assertThat(dto.sku()).isEqualTo("KB-01");
        }

        @Test
        @DisplayName("throws 'Product 42 not found' for an unknown id")
        void getUnknownIdThrowsNotFound() {
            when(repo.findById(42L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.get(42L))
                    .isInstanceOf(ProductNotFoundException.class)
                    .hasMessage("Product 42 not found");
        }
    }

    @Nested
    @DisplayName("search")
    class Search {

        @Test
        @DisplayName("without a query lists every product")
        void searchWithoutQueryListsAll() {
            when(repo.findAll()).thenReturn(List.of(Products.keyboard(), Products.soldOutMouse()));

            List<ProductDto> found = service.search(null);

            assertThat(found).extracting(ProductDto::sku).containsExactly("KB-01", "MS-01");
            verify(repo, never()).findByNameContainingIgnoreCase(any());
        }

        @Test
        @DisplayName("with a query delegates to the case-insensitive name search")
        void searchWithQueryMatchesByName() {
            when(repo.findByNameContainingIgnoreCase("keyboard")).thenReturn(List.of(Products.keyboard()));

            List<ProductDto> found = service.search("keyboard");

            assertThat(found).extracting(ProductDto::name).containsExactly("Mechanical Keyboard");
        }
    }

    @Nested
    @DisplayName("restock")
    class Restock {

        @Test
        @DisplayName("adds the delta to the stock and saves the product")
        void restockAddsTheDelta() {
            Product keyboard = Products.keyboard();
            when(repo.findById(1L)).thenReturn(Optional.of(keyboard));
            when(repo.save(keyboard)).thenReturn(keyboard);

            ProductDto dto = service.restock(1L, 3);

            assertThat(dto.stock()).isEqualTo(8);
            verify(repo).save(keyboard);
        }

        @Test
        @DisplayName("rejects a delta that would make the stock negative and changes nothing")
        void restockBelowZeroIsRejected() {
            Product product = aProduct().withStock(5).build();
            when(repo.findById(1L)).thenReturn(Optional.of(product));

            assertThatThrownBy(() -> service.restock(1L, -10))
                    .isInstanceOf(InsufficientStockException.class)
                    .hasMessageContaining("only 5 in stock");
            assertThat(product.stock()).isEqualTo(5);
            verify(repo, never()).save(any());
            verifyNoInteractions(prices);
        }
    }
}
