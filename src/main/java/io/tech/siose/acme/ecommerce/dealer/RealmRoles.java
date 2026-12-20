package io.tech.siose.acme.ecommerce.dealer;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.security.oauth2.jwt.Jwt;

/** The tenant roles identity-provider puts into {@code realm_access.roles} of the access token. */
public final class RealmRoles {

    private RealmRoles() {}

    /** The roles, or an empty set when the claim is missing or malformed (fail closed). */
    public static Set<String> of(Jwt jwt) {
        Object claim = jwt.getClaim("realm_access");
        if (!(claim instanceof Map<?, ?> realmAccess)) {
            return Set.of();
        }
        Object roles = realmAccess.get("roles");
        if (!(roles instanceof Collection<?> list)) {
            return Set.of();
        }
        Set<String> result = new LinkedHashSet<>();
        for (Object item : list) {
            if (item instanceof String role && !role.isBlank()) {
                result.add(role);
            }
        }
        return result;
    }
}
