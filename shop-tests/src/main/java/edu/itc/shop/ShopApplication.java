package edu.itc.shop;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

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
}
