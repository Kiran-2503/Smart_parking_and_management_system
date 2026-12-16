package com.smartpark.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.ConfigurableJWTProcessor;
import com.nimbusds.jwt.proc.DefaultJWTClaimsVerifier;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import com.smartpark.config.AppConfig;

import java.net.URI;
import java.net.URL;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Verifies Supabase Auth JWT access tokens using the project's JWKS endpoint
 * and an explicit JWS algorithm allowlist.
 */
public class SupabaseJwtValidator implements TokenValidator {

    private final ConfigurableJWTProcessor<SecurityContext> jwtProcessor;

    public SupabaseJwtValidator(AppConfig appConfig) {
        String supabaseUrl = appConfig.getSupabaseUrl()
                .orElseThrow(() -> new IllegalStateException("SMARTPARK_SUPABASE_URL is not configured."));

        String jwksEndpoint = supabaseUrl + "/auth/v1/.well-known/jwks.json";
        String expectedIssuer = supabaseUrl + "/auth/v1";

        Set<JWSAlgorithm> allowedAlgorithms = parseAllowedAlgorithms(appConfig.getSupabaseJwtAlgorithms());
        if (allowedAlgorithms.isEmpty()) {
            throw new IllegalStateException("No valid JWS algorithms configured for JWT verification.");
        }

        try {
            URL jwksUrl = URI.create(jwksEndpoint).toURL();
            JWKSource<SecurityContext> keySource = JWKSourceBuilder.create(jwksUrl).build();

            ConfigurableJWTProcessor<SecurityContext> processor = new DefaultJWTProcessor<>();
            processor.setJWSKeySelector(new JWSVerificationKeySelector<>(allowedAlgorithms, keySource));
            processor.setJWTClaimsSetVerifier(new DefaultJWTClaimsVerifier<>(
                    "authenticated",
                    new JWTClaimsSet.Builder().issuer(expectedIssuer).build(),
                    new HashSet<>(Set.of("sub", "iss", "exp", "aud"))
            ));
            this.jwtProcessor = processor;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to initialize Supabase JWKS validator.", ex);
        }
    }

    @Override
    public Optional<UUID> validateAndExtractUserId(String bearerToken) {
        if (bearerToken == null || bearerToken.isBlank()) {
            return Optional.empty();
        }
        try {
            JWTClaimsSet claims = jwtProcessor.process(bearerToken.trim(), null);
            String subject = claims.getSubject();
            if (subject == null || subject.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(UUID.fromString(subject));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private static Set<JWSAlgorithm> parseAllowedAlgorithms(String csv) {
        Set<JWSAlgorithm> algorithms = new HashSet<>();
        if (csv == null || csv.isBlank()) {
            return algorithms;
        }
        for (String token : csv.split(",")) {
            String name = token.trim();
            if (!name.isEmpty() && !"none".equalsIgnoreCase(name)) {
                algorithms.add(JWSAlgorithm.parse(name));
            }
        }
        return algorithms;
    }
}
