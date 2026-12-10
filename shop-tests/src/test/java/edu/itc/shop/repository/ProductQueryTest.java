package edu.itc.shop.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

@DataJpaTest
@ActiveProfiles("test")
@Sql("/fixtures/products.sql")
class ProductQueryTest {

    @Autowired ProductRepository repo;

    @Test
    void countsProductsCheaperThan2000Cents() {
        assertThat(repo.countByPriceCentsLessThan(2000)).isEqualTo(2);
    }
}
