package edu.itc.shop.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import edu.itc.shop.domain.Product;
import edu.itc.shop.repository.ProductRepository;
import edu.itc.shop.security.SecurityConfig;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(ProductPageController.class)
@Import(SecurityConfig.class)
@DisplayName("ProductPageController")
class ProductPageControllerTest {

    @Autowired MockMvcTester mvc;
    @MockitoBean ProductRepository repo;

    @Test
    @DisplayName("renders public HTML page with heading, formatted price, button and cart counter")
    void rendersProductHtmlWithoutAuthentication() {
        given(repo.findBySku("KB-01"))
                .willReturn(Optional.of(new Product("KB-01", "Mechanical Keyboard", 4990, 5)));

        assertThat(mvc.get().uri("/products/KB-01"))
                .hasStatusOk()
                .contentType().isCompatibleWith(MediaType.TEXT_HTML);

        assertThat(mvc.get().uri("/products/KB-01"))
                .bodyText()
                .contains("<h1>Mechanical Keyboard</h1>")
                .contains("data-testid=\"product-price\">49,90 €</p>")
                .contains("data-testid=\"cart-count\"")
                .contains(">Add to cart</button>");
    }

    @Test
    @DisplayName("returns 404 HTML when SKU does not exist")
    void returns404ForUnknownSku() {
        given(repo.findBySku("UNKNOWN")).willReturn(Optional.empty());

        assertThat(mvc.get().uri("/products/UNKNOWN"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyText()
                .contains("Product not found");
    }
}
