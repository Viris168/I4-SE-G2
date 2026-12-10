package edu.itc.shop.service;

import edu.itc.shop.domain.Money;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Client for the external price API: {@code GET /prices/{sku}} answers
 * {@code {"sku": "KB-01", "amount": "49.90", "currency": "EUR"}}.
 * A 5xx answer becomes a {@link PriceUnavailableException}.
 */
@Component
public class PriceClient {

    private final RestClient rest;

    public PriceClient(RestClient.Builder builder, @Value("${shop.price-api.base-url}") String baseUrl) {
        this.rest = builder.baseUrl(baseUrl).build();
    }

    public Money currentPrice(String sku) {
        Objects.requireNonNull(sku, "sku must not be null");
        PriceResponse price = rest.get()
                .uri("/prices/{sku}", sku)
                .retrieve()
                .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                    throw new PriceUnavailableException(String.valueOf(response.getStatusCode().value()));
                })
                .body(PriceResponse.class);
        if (price == null) {
            throw new PriceUnavailableException("empty response for " + sku);
        }
        return Money.of(price.amount(), price.currency());
    }

    /** Only the fields this client reads; the API may send more (such as sku). */
    private record PriceResponse(String amount, String currency) {
    }
}
