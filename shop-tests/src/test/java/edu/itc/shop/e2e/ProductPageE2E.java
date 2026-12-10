package edu.itc.shop.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;
import edu.itc.shop.domain.Product;
import edu.itc.shop.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

/**
 * End-to-end Playwright test for the product page ({@code /products/KB-01}).
 * Excluded from the default build via {@code @Tag("e2e")}; run explicitly with
 * {@code ./mvnw -q test -Dgroups=e2e} (embedded random port) or against a running server with
 * {@code ./mvnw -q test -Dgroups=e2e -Dshop.url=http://localhost:8080}.
 */
@Tag("e2e")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ProductPageE2E {

    @LocalServerPort
    int port;

    @Autowired
    ProductRepository repo;

    @BeforeEach
    void seedProduct() {
        if (repo.findBySku("KB-01").isEmpty()) {
            repo.save(new Product("KB-01", "Mechanical Keyboard", 4990, 5));
        }
    }

    @Test
    void productPageShowsHeadingAndPriceAndIncrementsCartCounter() {
        String configuredUrl = System.getProperty("shop.url");
        String baseUrl = (configuredUrl == null || configuredUrl.isBlank())
                ? "http://localhost:" + port
                : configuredUrl.replaceAll("/+$", "");

        try (Playwright playwright = Playwright.create();
                Browser browser = playwright.chromium().launch();
                BrowserContext context = browser.newContext();
                Page page = context.newPage()) {
            page.navigate(baseUrl + "/products/KB-01");

            Locator heading = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setLevel(1));
            assertThat(heading).hasText("Mechanical Keyboard");

            Locator price = page.getByTestId("product-price");
            assertThat(price).hasText("49,90 €");

            Locator cartCount = page.getByTestId("cart-count");
            assertThat(cartCount).hasText("0");

            Locator addToCart = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Add to cart"));
            addToCart.click();

            assertThat(cartCount).hasText("1");
        }
    }
}
