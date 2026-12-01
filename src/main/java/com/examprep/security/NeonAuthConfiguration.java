package com.examprep.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.StringUtils;

@Configuration
public class NeonAuthConfiguration {
    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, Environment environment) throws Exception {
        boolean authConfigured = StringUtils.hasText(environment.getProperty("NEON_AUTH_JWKS_URL"));

        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(authorize -> {
                if (authConfigured) {
                    authorize.requestMatchers("/api/auth/me", "/api/ai/**").authenticated();
                } else {
                    authorize.requestMatchers("/api/auth/me", "/api/ai/**").denyAll();
                }
                authorize.anyRequest().permitAll();
            });

        if (authConfigured) {
            http.oauth2ResourceServer(resourceServer -> resourceServer.jwt(Customizer.withDefaults()));
        }
        return http.build();
    }

    @Bean
    @Conditional(NeonAuthCondition.class)
    JwtDecoder jwtDecoder(Environment environment) {
        String jwksUrl = environment.getRequiredProperty("NEON_AUTH_JWKS_URL");
        String issuer = environment.getRequiredProperty("NEON_AUTH_BASE_URL");
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwksUrl).build();
        OAuth2TokenValidator<Jwt> validator = JwtValidators.createDefaultWithIssuer(issuer);
        decoder.setJwtValidator(validator);
        return decoder;
    }
}
