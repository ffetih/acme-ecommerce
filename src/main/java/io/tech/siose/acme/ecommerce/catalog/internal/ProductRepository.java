package io.tech.siose.acme.ecommerce.catalog.internal;

import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.ListCrudRepository;

public interface ProductRepository extends ListCrudRepository<Product, String> {

    List<Product> findByCustomerCodeAndActiveTrueOrderBySkuAsc(String customerCode);

    Optional<Product> findBySkuAndCustomerCodeAndActiveTrue(String sku, String customerCode);
}
