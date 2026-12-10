package edu.itc.shop.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import edu.itc.shop.domain.Money;
import edu.itc.shop.repository.ProductRepository;
import edu.itc.shop.security.JwtService;
import edu.itc.shop.service.PriceClient;
import edu.itc.shop.service.PriceUnavailableException;
import edu.itc.shop.web.dto.CreateProduct;
import edu.itc.shop.web.dto.ProductDto;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
@DisplayName("Product API full-stack integration tests")
class ProductApiIT {

    @Autowired
    TestRestTemplate rest;

    @Autowired
    JwtService jwt;

    @Autowired
    ProductRepository repo;

    @MockitoBean
    PriceClient prices;

    @BeforeEach
    void cleanDatabase() {
        repo.deleteAll();
    }

    @Test
    @DisplayName("POST /api/products creates product with Location and GET returns it")
    void createAndFetchProductRoundTrip() {
        given(prices.currentPrice("KB-01")).willReturn(Money.of("49.90"));
        HttpHeaders admin = bearer(jwt.issue("admin", List.of("ROLE_ADMIN")));

        ResponseEntity<ProductDto> created = rest.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new CreateProduct("KB-01", "Mechanical Keyboard"), admin),
                ProductDto.class);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getHeaders().getLocation()).isNotNull();

        ResponseEntity<ProductDto> fetched = rest.exchange(
                created.getHeaders().getLocation(),
                HttpMethod.GET,
                new HttpEntity<>(admin),
                ProductDto.class);

        assertThat(fetched.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(fetched.getBody()).isNotNull();
        assertThat(fetched.getBody().name()).isEqualTo("Mechanical Keyboard");
        assertThat(fetched.getBody().priceCents()).isEqualTo(4990);
    }

    @Test
    @DisplayName("GET /api/products/999 returns 404 ProblemDetail")
    void unknownProductReturns404ProblemDetail() {
        HttpHeaders user = bearer(jwt.issue("alice", List.of("ROLE_USER")));

        ResponseEntity<ProblemDetail> response = rest.exchange(
                "/api/products/999",
                HttpMethod.GET,
                new HttpEntity<>(user),
                ProblemDetail.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getDetail()).isEqualTo("Product 999 not found");
    }

    @Test
    @DisplayName("GET list, PATCH restock, validation 400, conflict 409, and 503 price error")
    void fullApiFlowsAndErrorMapping() {
        given(prices.currentPrice("KB-02")).willReturn(Money.of("19.90"));
        given(prices.currentPrice("DOWN-1")).willThrow(new PriceUnavailableException("503"));
        HttpHeaders admin = bearer(jwt.issue("admin", List.of("ROLE_ADMIN")));

        ResponseEntity<ProductDto> created = rest.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new CreateProduct("KB-02", "Compact Mouse"), admin),
                ProductDto.class);
        Long id = created.getBody().id();

        ResponseEntity<ProductDto[]> listed = rest.exchange(
                "/api/products?q=Mouse", HttpMethod.GET, new HttpEntity<>(admin), ProductDto[].class);
        assertThat(listed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listed.getBody()).hasSize(1);

        ResponseEntity<ProductDto> restocked = rest.exchange(
                "/api/products/" + id + "/stock?delta=5", HttpMethod.PATCH, new HttpEntity<>(admin), ProductDto.class);
        assertThat(restocked.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(restocked.getBody().stock()).isEqualTo(5);

        ResponseEntity<ProblemDetail> insufficient = rest.exchange(
                "/api/products/" + id + "/stock?delta=-10", HttpMethod.PATCH, new HttpEntity<>(admin), ProblemDetail.class);
        assertThat(insufficient.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        ResponseEntity<ProblemDetail> invalid = rest.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new CreateProduct("KB-03", ""), admin),
                ProblemDetail.class);
        assertThat(invalid.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        ResponseEntity<ProblemDetail> unavailable = rest.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new CreateProduct("DOWN-1", "Offline Item"), admin),
                ProblemDetail.class);
        assertThat(unavailable.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    @DisplayName("security enforces missing, expired, malformed tokens (401) and non-admin writes (403)")
    void securityRejectsInvalidTokensAndNonAdminWrites() {
        ResponseEntity<ProblemDetail> anonymous = rest.getForEntity("/api/products", ProblemDetail.class);
        assertThat(anonymous.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        String expired = jwt.issue("alice", List.of("ROLE_USER"), Duration.ofSeconds(-10));
        ResponseEntity<ProblemDetail> expiredResp = rest.exchange(
                "/api/products", HttpMethod.GET, new HttpEntity<>(bearer(expired)), ProblemDetail.class);
        assertThat(expiredResp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(expiredResp.getBody().getDetail()).isEqualTo("expired");

        ResponseEntity<ProblemDetail> malformed = rest.exchange(
                "/api/products", HttpMethod.GET, new HttpEntity<>(bearer("not-a-jwt")), ProblemDetail.class);
        assertThat(malformed.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        HttpHeaders user = bearer(jwt.issue("alice", List.of("ROLE_USER")));
        ResponseEntity<ProblemDetail> forbidden = rest.exchange(
                "/api/products",
                HttpMethod.POST,
                new HttpEntity<>(new CreateProduct("KB-09", "Blocked"), user),
                ProblemDetail.class);
        assertThat(forbidden.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    private static HttpHeaders bearer(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
