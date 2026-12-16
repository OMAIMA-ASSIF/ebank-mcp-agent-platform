package net.omaima.creditservice.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakRealmRoleConverterTests {

    private final KeycloakRealmRoleConverter converter = new KeycloakRealmRoleConverter();

    @Test
    void mapsKeycloakRealmRolesToSpringAuthorities() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("Client", "Conseiller", "TELEGRAM_BOT")))
                .build();

        assertThat(converter.convert(jwt))
                .extracting("authority")
                .containsExactlyInAnyOrder("ROLE_Client", "ROLE_Conseiller", "ROLE_TELEGRAM_BOT");
    }
}
