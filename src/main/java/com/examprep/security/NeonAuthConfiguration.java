package com.examprep.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;

@Configuration
public class NeonAuthConfiguration {
    @Bean
    SecurityFilterChain apiSecurity(
        HttpSecurity http,
        Environment environment,
        CorsConfigurationSource corsConfigurationSource
    ) throws Exception {
        boolean authConfigured = StringUtils.hasText(environment.getProperty("NEON_AUTH_JWKS_URL"));

        http.csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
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
    CorsConfigurationSource corsConfigurationSource(Environment environment) {
        String origins = environment.getProperty("CORS_ALLOWED_ORIGINS", "*");
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.stream(origins.split(","))
            .map(String::trim)
            .filter(StringUtils::hasText)
            .toList());
        configuration.setAllowedMethods(List.of(
            HttpMethod.GET.name(),
            HttpMethod.POST.name(),
            HttpMethod.OPTIONS.name()
        ));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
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
