package edu.itc.shop;

import edu.itc.shop.domain.Product;
import edu.itc.shop.repository.ProductRepository;
import java.time.Clock;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

@SpringBootApplication
public class ShopApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShopApplication.class, args);
    }

    /** System clock for ProductService; tests pass a Clock.fixed instead. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    /** Seeds a sample product for local runs (spring-boot:run / manual e2e); no-op in web/rest slices and test profile. */
    @Bean
    @Profile("!test")
    ApplicationRunner seedDefaultCatalogue(ObjectProvider<ProductRepository> repoProvider) {
        return args -> repoProvider.ifAvailable(repo -> {
            if (repo.findBySku("KB-01").isEmpty()) {
                repo.save(new Product("KB-01", "Mechanical Keyboard", 4990, 5));
            }
        });
    }
}
