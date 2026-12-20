package io.tech.siose.acme.ecommerce.ordering;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.tech.siose.acme.ecommerce.ErrorHandling;
import io.tech.siose.acme.ecommerce.SecurityConfiguration;
import io.tech.siose.acme.ecommerce.dealer.Dealer;
import io.tech.siose.acme.ecommerce.dealer.DealerResolver;
import io.tech.siose.acme.ecommerce.dealer.DealerResolverTest;
import io.tech.siose.acme.ecommerce.ordering.internal.Order;
import io.tech.siose.acme.ecommerce.ordering.internal.OrderLine;
import io.tech.siose.acme.ecommerce.ordering.internal.OrderService;
import io.tech.siose.acme.ecommerce.ordering.internal.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderController.class)
@Import({SecurityConfiguration.class, ErrorHandling.class, DealerResolver.class})
@DisplayName("OrderController: the dealer comes from the token, never from the request")
class OrderControllerTest {

    private static final Dealer DNN_34_0012 = new Dealer("DNN-34-0012", "DNN");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orders;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    @DisplayName("No token: 401, and nothing is ordered")
    void noToken() throws Exception {
        mockMvc.perform(post("/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[]}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(orders);
    }

    @Test
    @DisplayName("A staff token is not a dealer: 403")
    void staffCannotOrder() throws Exception {
        mockMvc.perform(get("/v1/orders").with(jwt().jwt(DealerResolverTest.token("ops-editor", "ecommerce.dnn"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(orders);
    }

    @Test
    @DisplayName("A dealer places an order: 201 with a Location header, for the dealer in the token")
    void placesOrder() throws Exception {
        UUID orderId = UUID.randomUUID();
        Order placed = new Order(
                orderId,
                0,
                "DNN",
                "DNN-34-0012",
                OrderStatus.PLACED,
                Instant.parse("2026-12-20T10:00:00Z"),
                new BigDecimal("450.00"),
                List.of(new OrderLine(
                        UUID.randomUUID(),
                        "DNN-YOG-001",
                        "Yoghurt 1 kg",
                        10,
                        new BigDecimal("45.00"),
                        new BigDecimal("450.00"))));
        when(orders.place(eq(DNN_34_0012), any())).thenReturn(placed);

        mockMvc.perform(post("/v1/orders")
                        .with(jwt().jwt(DealerResolverTest.token("dnn-34-0012", "ecommerce.dnn")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"sku\":\"DNN-YOG-001\",\"quantity\":10}]}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/v1/orders/" + orderId))
                .andExpect(jsonPath("$.dealer").value("DNN-34-0012"))
                .andExpect(jsonPath("$.lines[0].quantity").value(10))
                .andExpect(jsonPath("$.lines[0].productName").value("Yoghurt 1 kg"));

        verify(orders).place(eq(DNN_34_0012), any());
    }

    @Test
    @DisplayName("A request without lines is a 400")
    void noLines() throws Exception {
        mockMvc.perform(post("/v1/orders")
                        .with(jwt().jwt(DealerResolverTest.token("dnn-34-0012", "ecommerce.dnn")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
