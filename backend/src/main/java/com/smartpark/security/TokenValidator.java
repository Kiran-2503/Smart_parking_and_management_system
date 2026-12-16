package com.smartpark.security;

import java.util.Optional;
import java.util.UUID;

/**
 * Abstraction for server-side verification of Supabase Auth access tokens.
 */
public interface TokenValidator {

    Optional<UUID> validateAndExtractUserId(String bearerToken);
}
