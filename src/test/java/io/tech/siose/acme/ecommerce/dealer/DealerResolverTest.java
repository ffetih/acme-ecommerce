package io.tech.siose.acme.ecommerce.dealer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

@DisplayName("DealerResolver takes the dealer from the token and requires this app's customer role")
public class DealerResolverTest {

    private final DealerResolver resolver = new DealerResolver("ecommerce.");

    @Test
    @DisplayName("dnn-34-0012 with ecommerce.dnn is dealer DNN-34-0012 of customer DNN")
    void dealerWithRole() {
        assertThat(resolver.from(token("dnn-34-0012", "ecommerce.dnn"))).isEqualTo(new Dealer("DNN-34-0012", "DNN"));
    }

    @Test
    @DisplayName("The reporting role alone does not allow ordering: each app has its own role")
    void reportingRoleIsNotEnough() {
        assertThatThrownBy(() -> resolver.from(token("dnn-34-0012", "reporting.dnn")))
                .isInstanceOf(NotADealerException.class)
                .hasMessageContaining("ecommerce.dnn");
    }

    @Test
    @DisplayName("Another customer's role does not make an NST-named user an NST dealer")
    void roleOfAnotherCustomer() {
        assertThatThrownBy(() -> resolver.from(token("nst-01-0001", "ecommerce.dnn")))
                .isInstanceOf(NotADealerException.class);
    }

    @Test
    @DisplayName("Staff users such as ops-editor are not dealers")
    void staffUser() {
        assertThatThrownBy(() -> resolver.from(token("ops-editor", "ecommerce.dnn")))
                .isInstanceOf(NotADealerException.class);
    }

    public static Jwt token(String username, String... roles) {
        return Jwt.withTokenValue("t")
                .header("alg", "RS256")
                .subject("user-1")
                .claim("preferred_username", username)
                .claim("azp", "acme-ecommerce")
                .claim("realm_access", Map.of("roles", List.of(roles)))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }
}
