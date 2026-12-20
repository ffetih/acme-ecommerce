package io.tech.siose.acme.ecommerce.ordering;

import io.tech.siose.acme.ecommerce.dealer.Dealer;
import io.tech.siose.acme.ecommerce.dealer.DealerResolver;
import io.tech.siose.acme.ecommerce.ordering.internal.Order;
import io.tech.siose.acme.ecommerce.ordering.internal.OrderService;
import io.tech.siose.acme.ecommerce.ordering.internal.OrderService.RequestedLine;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * A dealer's orders. The dealer always comes from the token: there is no dealer or customer field
 * in any request.
 */
@RestController
@RequestMapping("/v1/orders")
class OrderController {

    private final OrderService orders;
    private final DealerResolver dealers;

    OrderController(OrderService orders, DealerResolver dealers) {
        this.orders = orders;
        this.dealers = dealers;
    }

    @PostMapping
    ResponseEntity<OrderView> place(@AuthenticationPrincipal Jwt jwt, @RequestBody PlaceOrderRequest request) {
        Dealer dealer = dealers.from(jwt);
        if (request == null || request.lines() == null) {
            throw new IllegalArgumentException("An order needs at least one line");
        }
        List<RequestedLine> lines = request.lines().stream()
                .map(line -> new RequestedLine(line.sku(), line.quantity() == null ? 0 : line.quantity()))
                .toList();
        Order order = orders.place(dealer, lines);
        return ResponseEntity.created(URI.create("/v1/orders/" + order.id())).body(OrderView.of(order));
    }

    @GetMapping
    List<OrderView> mine(@AuthenticationPrincipal Jwt jwt) {
        return orders.ordersOf(dealers.from(jwt)).stream().map(OrderView::of).toList();
    }

    @GetMapping("/{orderId}")
    OrderView one(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID orderId) {
        return orders.orderOf(dealers.from(jwt), orderId)
                .map(OrderView::of)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    record PlaceOrderRequest(List<RequestLine> lines) {}

    record RequestLine(String sku, Integer quantity) {}

    record OrderView(
            UUID id, String dealer, String status, Instant placedAt, BigDecimal total, List<LineView> lines) {

        static OrderView of(Order order) {
            return new OrderView(
                    order.id(),
                    order.dealerCode(),
                    order.status().name(),
                    order.placedAt(),
                    order.total(),
                    order.lines().stream()
                            .map(line -> new LineView(
                                    line.lineId(),
                                    line.sku(),
                                    line.productName(),
                                    line.quantity(),
                                    line.unitPrice(),
                                    line.lineTotal()))
                            .toList());
        }
    }

    record LineView(
            UUID lineId, String sku, String productName, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
}
