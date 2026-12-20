package io.tech.siose.acme.ecommerce.ordering.internal;

import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.ListCrudRepository;

public interface OrderRepository extends ListCrudRepository<Order, UUID> {

    List<Order> findByDealerCodeOrderByPlacedAtDesc(String dealerCode);
}
