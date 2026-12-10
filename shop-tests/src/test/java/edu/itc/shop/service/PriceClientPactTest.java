package edu.itc.shop.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import edu.itc.shop.domain.Money;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.web.client.RestClient;

/**
 * Consumer side of the contract between the shop and the price API.
 * Running it writes target/pacts/shop-price-api.json; the copy committed in
 * src/test/resources/pacts is what the price API team verifies against.
 * The response bodies list only the fields {@link PriceClient} reads.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "price-api")
@DisplayName("PriceClient contract with the price API")
class PriceClientPactTest {

    @Pact(consumer = "shop", provider = "price-api")
    V4Pact priceOfKnownSku(PactDslWithProvider builder) {
        return builder
                .given("product KB-01 has a price")
                .uponReceiving("a request for the current price of KB-01")
                .path("/prices/KB-01")
                .method("GET")
                .willRespondWith()
                .status(200)
                .headers(Map.of("Content-Type", "application/json"))
                .body(new PactDslJsonBody()
                        .stringMatcher("amount", "\\d+\\.\\d{2}", "49.90")
                        .stringMatcher("currency", "[A-Z]{3}", "EUR"))
                .toPact(V4Pact.class);
    }

    @Pact(consumer = "shop", provider = "price-api")
    V4Pact priceServiceDown(PactDslWithProvider builder) {
        return builder
                .given("the price service is unavailable")
                .uponReceiving("a request for a price while the service is down")
                .path("/prices/KB-01")
                .method("GET")
                .willRespondWith()
                .status(503)
                .toPact(V4Pact.class);
    }

    @Test
    @PactTestFor(pactMethod = "priceOfKnownSku")
    @DisplayName("reads amount and currency of a known SKU")
    void readsThePriceOfAKnownSku(MockServer mockServer) {
        PriceClient client = new PriceClient(RestClient.builder(), mockServer.getUrl());

        Money price = client.currentPrice("KB-01");

        assertThat(price).isEqualTo(Money.of("49.90", "EUR"));
    }

    @Test
    @PactTestFor(pactMethod = "priceServiceDown")
    @DisplayName("turns a 503 into PriceUnavailableException")
    void serviceDownBecomesPriceUnavailable(MockServer mockServer) {
        PriceClient client = new PriceClient(RestClient.builder(), mockServer.getUrl());

        assertThatThrownBy(() -> client.currentPrice("KB-01"))
                .isInstanceOf(PriceUnavailableException.class)
                .hasMessage("503");
    }
}
