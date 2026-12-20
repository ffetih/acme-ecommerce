package io.tech.siose.acme.ecommerce;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Swagger UI and the API description are public, point at identity-provider, and open nothing else. */
@SpringBootTest(properties = "acme.issuer-uri=http://id.example.test/realms/acme")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@DisplayName("API documentation")
class OpenApiIT {

    private static final String SCHEME = "$.components.securitySchemes['dealer-login']";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtDecoder jwtDecoder; // no issuer discovery in tests

    @Test
    @DisplayName("The OpenAPI document is public and its login goes to identity-provider with PKCE-capable URLs")
    void documentPointsAtIdentityProvider() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(SCHEME + ".type").value("oauth2"))
                .andExpect(jsonPath(SCHEME + ".flows.authorizationCode.authorizationUrl")
                        .value("http://id.example.test/realms/acme/protocol/openid-connect/auth"))
                .andExpect(jsonPath(SCHEME + ".flows.authorizationCode.tokenUrl")
                        .value("http://id.example.test/realms/acme/protocol/openid-connect/token"))
                .andExpect(jsonPath("$.paths['/v1/orders']").exists())
                .andExpect(jsonPath("$.paths['/actuator/health']").doesNotExist());
    }

    @Test
    @DisplayName("Swagger UI is public")
    void swaggerUiIsPublic() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Opening the docs did not open the API: no token is still 401")
    void apiStillNeedsToken() throws Exception {
        mockMvc.perform(get("/v1/orders")).andExpect(status().isUnauthorized());
    }
}
