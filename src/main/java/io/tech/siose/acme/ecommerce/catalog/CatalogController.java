package io.tech.siose.acme.ecommerce.catalog;

import io.tech.siose.acme.ecommerce.dealer.Dealer;
import io.tech.siose.acme.ecommerce.dealer.DealerResolver;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** A dealer sees its own customer's catalogue: a DNN dealer never sees NST products. */
@RestController
class CatalogController {

    private final Catalog catalog;
    private final DealerResolver dealers;

    CatalogController(Catalog catalog, DealerResolver dealers) {
        this.catalog = catalog;
        this.dealers = dealers;
    }

    @GetMapping("/v1/catalog")
    List<CatalogItem> catalog(@AuthenticationPrincipal Jwt jwt) {
        Dealer dealer = dealers.from(jwt);
        return catalog.forCustomer(dealer.customer());
    }
}
