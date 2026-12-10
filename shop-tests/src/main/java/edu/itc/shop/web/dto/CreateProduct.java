package edu.itc.shop.web.dto;

import jakarta.validation.constraints.NotBlank;

/** Request body for creating a product; the price comes from the price API. */
public record CreateProduct(@NotBlank String sku, @NotBlank String name) {
}
