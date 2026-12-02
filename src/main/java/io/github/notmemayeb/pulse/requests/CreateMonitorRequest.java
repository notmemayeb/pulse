package io.github.notmemayeb.pulse.requests;

import io.github.notmemayeb.pulse.models.HttpMethod;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record CreateMonitorRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @URL(regexp = "^https?://.*") String url,
        HttpMethod method,
        @Min(100) @Max(599) Integer expectedStatus,
        @Min(10) @Max(3600) Integer intervalSeconds,
        @Min(100) @Max(30000) Integer timeoutMs
) {
    public CreateMonitorRequest {
        if (method == null) method = HttpMethod.GET;
        if (expectedStatus == null) expectedStatus = 200;
        if (intervalSeconds == null) intervalSeconds = 60;
        if (timeoutMs == null) timeoutMs = 5000;
    }
}
