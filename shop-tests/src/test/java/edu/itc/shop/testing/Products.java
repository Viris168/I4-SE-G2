package edu.itc.shop.testing;

import static edu.itc.shop.testing.ProductBuilder.aProduct;

import edu.itc.shop.domain.Product;

/** Object mother: the named products the tests talk about. Each call returns a new instance. */
public final class Products {

    private Products() {
    }

    /** KB-01, "Mechanical Keyboard", 49.90, 5 in stock. */
    public static Product keyboard() {
        return aProduct().withSku("KB-01").withName("Mechanical Keyboard").withPriceCents(4990).withStock(5).build();
    }

    /** MS-01, "Wireless Mouse", 19.90, none in stock. */
    public static Product soldOutMouse() {
        return aProduct().withSku("MS-01").withName("Wireless Mouse").withPriceCents(1990).withStock(0).build();
    }
}
