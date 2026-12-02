package io.github.notmemayeb.pulse.requests;

import io.github.notmemayeb.pulse.models.HttpMethod;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

public record UpdateMonitorRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @URL(regexp = "^https?://.*") String url,
        @NotNull HttpMethod method,
        @NotNull @Min(100) @Max(599) Integer expectedStatus,
        @NotNull @Min(10) @Max(3600) Integer intervalSeconds,
        @NotNull @Min(100) @Max(10000) Integer timeoutMs
) {
}
