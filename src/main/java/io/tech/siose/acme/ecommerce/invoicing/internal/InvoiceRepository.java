package io.tech.siose.acme.ecommerce.invoicing.internal;

import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.ListCrudRepository;

public interface InvoiceRepository extends ListCrudRepository<Invoice, UUID> {

    boolean existsByOrderId(UUID orderId);

    List<Invoice> findByDealerCodeOrderByIssuedAtDesc(String dealerCode);
}
