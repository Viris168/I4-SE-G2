package edu.itc.shop.web;

import edu.itc.shop.domain.Money;
import edu.itc.shop.domain.Product;
import edu.itc.shop.repository.ProductRepository;
import edu.itc.shop.util.MoneyFormatter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

/** Public HTML product page ({@code GET /products/{sku}}) exercised by the Playwright e2e test. */
@RestController
@RequestMapping("/products")
public class ProductPageController {

    private static final MediaType HTML_UTF8 = new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8);

    private final ProductRepository repo;
    private final MoneyFormatter formatter = new MoneyFormatter(Locale.GERMANY);

    public ProductPageController(ProductRepository repo) {
        this.repo = repo;
    }

    @GetMapping(value = "/{sku}", produces = "text/html;charset=UTF-8")
    public ResponseEntity<String> show(@PathVariable String sku) {
        Optional<Product> found = repo.findBySku(sku);
        if (found.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(HTML_UTF8)
                    .body("<!doctype html><html lang=\"en\"><body><h1>Product not found</h1></body></html>");
        }

        Product product = found.get();
        String name = HtmlUtils.htmlEscape(product.name(), "UTF-8");
        String code = HtmlUtils.htmlEscape(product.sku(), "UTF-8");
        String price = HtmlUtils.htmlEscape(
                formatter.format(Money.of(BigDecimal.valueOf(product.priceCents(), 2), "EUR")),
                "UTF-8");

        String html = """
                <!doctype html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <title>%s</title>
                </head>
                <body>
                  <header>
                    <span>Cart: <strong data-testid="cart-count" aria-live="polite">0</strong></span>
                  </header>
                  <main>
                    <h1>%s</h1>
                    <p data-testid="product-sku">%s</p>
                    <p data-testid="product-price">%s</p>
                    <button type="button" data-testid="add-to-cart" id="add-to-cart">Add to cart</button>
                  </main>
                  <script>
                    (function () {
                      let count = 0;
                      const counter = document.querySelector('[data-testid="cart-count"]');
                      document.getElementById('add-to-cart').addEventListener('click', function () {
                        count += 1;
                        counter.textContent = String(count);
                      });
                    })();
                  </script>
                </body>
                </html>
                """.formatted(name, name, code, price);

        return ResponseEntity.ok().contentType(HTML_UTF8).body(html);
    }
}
