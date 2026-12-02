package io.github.notmemayeb.pulse.responses;

import io.github.notmemayeb.pulse.models.HttpMethod;
import io.github.notmemayeb.pulse.models.Monitor;
import io.github.notmemayeb.pulse.models.MonitorState;

import java.time.Instant;


public record MonitorResponse(
        Long id,
        String name,
        String url,
        HttpMethod method,
        MonitorState state,
        Integer expectedStatus,
        Integer intervalSeconds,
        Integer timeoutMs,
        Instant createdAt,
        Instant updatedAt
)   {
    public static MonitorResponse from(Monitor monitor) {
        return new MonitorResponse(
                monitor.getId(),
                monitor.getName(),
                monitor.getUrl(),
                monitor.getMethod(),
                monitor.getState(),
                monitor.getExpectedStatus(),
                monitor.getIntervalSeconds(),
                monitor.getTimeoutMs(),
                monitor.getCreatedAt(),
                monitor.getUpdatedAt()
        );
    }
}
