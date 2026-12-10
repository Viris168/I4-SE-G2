package edu.itc.shop.security;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.itc.shop.service.ProductService;
import edu.itc.shop.web.ProductController;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductController.class)
@Import({SecurityConfig.class, JwtFilter.class})
class JwtFilterTest {

    @Autowired MockMvc mvc;
    @MockitoBean ProductService service;
    @MockitoBean JwtService jwt;

    @Test
    void noHeaderReturns401AndNeverCallsJwt() throws Exception {
        mvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized());

        then(jwt).shouldHaveNoInteractions();
    }

    @Test
    void validBearerAuthenticatesUser() throws Exception {
        given(jwt.parse("good")).willReturn(new JwtClaims("alice", List.of("ROLE_USER")));
        given(service.search(null)).willReturn(List.of());

        mvc.perform(get("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer good"))
                .andExpect(status().isOk())
                .andExpect(authenticated().withUsername("alice"));
    }

    @Test
    void expiredBearerReturns401WithDetail() throws Exception {
        given(jwt.parse("old")).willThrow(new JwtException("expired"));

        mvc.perform(get("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer old"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("expired"));
    }
}
