package io.tech.siose.acme.ecommerce.catalog;

import io.tech.siose.acme.ecommerce.catalog.internal.Product;
import io.tech.siose.acme.ecommerce.catalog.internal.ProductRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * The catalog module's public API. Other modules (ordering) ask it for products and prices; they
 * never see {@link Product} or the repository behind it.
 */
@Service
public class Catalog {

    private final ProductRepository products;

    Catalog(ProductRepository products) {
        this.products = products;
    }

    /** The active products a customer sells, by SKU. */
    public List<CatalogItem> forCustomer(String customerCode) {
        return products.findByCustomerCodeAndActiveTrueOrderBySkuAsc(customerCode).stream()
                .map(Catalog::toItem)
                .toList();
    }

    /** One active product of this customer; empty if unknown, inactive or another customer's. */
    public Optional<CatalogItem> find(String customerCode, String sku) {
        return products.findBySkuAndCustomerCodeAndActiveTrue(sku, customerCode).map(Catalog::toItem);
    }

    private static CatalogItem toItem(Product product) {
        return new CatalogItem(product.sku(), product.name(), product.category(), product.unitPrice());
    }
}
