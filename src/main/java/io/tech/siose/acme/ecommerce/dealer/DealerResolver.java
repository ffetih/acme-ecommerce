package io.tech.siose.acme.ecommerce.dealer;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Works out the dealer from the access token, and from nothing else.
 *
 * <p>The username is the dealer code ({@code dnn-34-0012}; Keycloak keeps it in lower case). Its
 * prefix names the customer, and the token must also carry that customer's role for this app, e.g.
 * {@code ecommerce.dnn}. Each Acme app has its own role prefix ({@code reporting.} for
 * acme-reporting), so a dealer can be allowed to order without seeing reports, or the other way
 * round.
 */
@Component
public class DealerResolver {

    private static final Pattern DEALER_CODE = Pattern.compile("^([A-Z]{3})-\\d{2}-\\d{4}$");

    private final String rolePrefix;

    public DealerResolver(@Value("${acme.customer-role-prefix}") String rolePrefix) {
        this.rolePrefix = rolePrefix;
    }

    public Dealer from(Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        if (username == null || username.isBlank()) {
            throw new NotADealerException("the token has no preferred_username");
        }
        String code = username.toUpperCase(Locale.ROOT);
        Matcher matcher = DEALER_CODE.matcher(code);
        if (!matcher.matches()) {
            throw new NotADealerException("'" + username + "' is not a dealer username");
        }
        String customer = matcher.group(1);
        String requiredRole = rolePrefix + customer.toLowerCase(Locale.ROOT);
        if (!RealmRoles.of(jwt).contains(requiredRole)) {
            throw new NotADealerException("the token lacks the role " + requiredRole);
        }
        return new Dealer(code, customer);
    }
}
