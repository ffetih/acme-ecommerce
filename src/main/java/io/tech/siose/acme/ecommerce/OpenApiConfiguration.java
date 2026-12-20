package io.tech.siose.acme.ecommerce;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The OpenAPI document behind Swagger UI. One security scheme, a dealer login through
 * identity-provider: Swagger UI sends the browser to Keycloak's login page, gets the code back on
 * its redirect page and exchanges it for tokens with PKCE. The token endpoint call comes from the
 * browser, which is why the client needs Web Origins (CORS) in identity-provider.
 */
@Configuration
public class OpenApiConfiguration {

    static final String DEALER_LOGIN = "dealer-login";

    @Bean
    OpenAPI ecommerceOpenApi(@Value("${acme.issuer-uri}") String issuerUri) {
        String oidc = issuerUri.replaceAll("/+$", "") + "/protocol/openid-connect";
        SecurityScheme dealerLogin = new SecurityScheme()
                .type(SecurityScheme.Type.OAUTH2)
                .description("Sign in as a dealer, e.g. dnn-34-0012 (Authorization Code + PKCE)")
                .flows(new OAuthFlows()
                        .authorizationCode(new OAuthFlow()
                                .authorizationUrl(oidc + "/auth")
                                .tokenUrl(oidc + "/token")
                                .scopes(new Scopes().addString("openid", "OpenID Connect sign-in"))));
        return new OpenAPI()
                .info(new Info()
                        .title("acme-ecommerce")
                        .version("v1")
                        .description("B2B ordering for the dealers of Acme's customers. The dealer always comes "
                                + "from the access token, never from the request."))
                .components(new Components().addSecuritySchemes(DEALER_LOGIN, dealerLogin))
                .addSecurityItem(new SecurityRequirement().addList(DEALER_LOGIN, List.of("openid")));
    }
}
