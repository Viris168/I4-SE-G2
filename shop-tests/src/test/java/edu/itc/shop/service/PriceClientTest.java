package edu.itc.shop.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import edu.itc.shop.domain.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;

@RestClientTest(PriceClient.class)
@TestPropertySource(properties = "shop.price-api.base-url=")
@DisplayName("PriceClient (@RestClientTest)")
class PriceClientTest {

    @Autowired
    PriceClient client;

    @Autowired
    MockRestServiceServer server;

    @Test
    @DisplayName("parses a 200 JSON price response into Money")
    void parsesThePrice() {
        server.expect(requestTo("/prices/KB-01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"sku":"KB-01","amount":"49.90","currency":"EUR"}
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.currentPrice("KB-01")).isEqualTo(Money.of("49.90"));
        server.verify();
    }

    @Test
    @DisplayName("maps a 500 server error to PriceUnavailableException")
    void serverErrorBecomesPriceUnavailable() {
        server.expect(requestTo("/prices/KB-01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withServerError());

        assertThatThrownBy(() -> client.currentPrice("KB-01"))
                .isInstanceOf(PriceUnavailableException.class)
                .hasMessage("500");
        server.verify();
    }

    @Test
    @DisplayName("maps a 503 service unavailable to PriceUnavailableException")
    void serviceUnavailableBecomesPriceUnavailable() {
        server.expect(requestTo("/prices/KB-01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withServiceUnavailable());

        assertThatThrownBy(() -> client.currentPrice("KB-01"))
                .isInstanceOf(PriceUnavailableException.class)
                .hasMessage("503");
        server.verify();
    }
}
