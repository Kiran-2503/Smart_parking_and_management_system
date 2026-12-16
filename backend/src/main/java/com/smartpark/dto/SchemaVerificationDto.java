package com.smartpark.dto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Immutable DTO representing database connectivity and schema verification results.
 */
public final class SchemaVerificationDto {

    private final String status;
    private final boolean connectivityOk;
    private final Map<String, Boolean> tables;

    public SchemaVerificationDto(String status, boolean connectivityOk, Map<String, Boolean> tables) {
        this.status = status;
        this.connectivityOk = connectivityOk;
        this.tables = Collections.unmodifiableMap(new LinkedHashMap<>(tables));
    }

    public String getStatus() {
        return status;
    }

    public boolean isConnectivityOk() {
        return connectivityOk;
    }

    public Map<String, Boolean> getTables() {
        return tables;
    }
}
