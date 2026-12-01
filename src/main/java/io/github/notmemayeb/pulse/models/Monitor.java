package io.github.notmemayeb.pulse.models;

import jakarta.persistence.*;
import java.time.Clock;
import java.time.Instant;

@Entity
public class Monitor{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String url;
    @Enumerated(EnumType.STRING)
    private HttpMethod method;
    private int expectedStatus;
    private int intervalSeconds;
    private int timeoutMs;
    @Enumerated(EnumType.STRING)
    private MonitorState state;
    private Instant createdAt;
    private Instant updatedAt;

    protected  Monitor() {
    }

    public Monitor(String name, String url, HttpMethod method, int expectedStatus, int intervalSeconds, int timeoutMs, Instant now) {
        this.createdAt = now;
        this.state = MonitorState.ACTIVE;
        this.update(name, url, method, expectedStatus, intervalSeconds, timeoutMs, now);
    }

    public void update(String name, String url, HttpMethod method, int expectedStatus, int intervalSeconds, int timeoutMs, Instant now) {
        this.name = name;
        this.url = url;
        this.method = method;
        this.expectedStatus = expectedStatus;
        this.intervalSeconds = intervalSeconds;
        this.timeoutMs = timeoutMs;
        this.updatedAt = now;
    }


    public void pause(Instant now) {
        this.state = MonitorState.PAUSED;
        this.updatedAt = now;
    }

    public void resume(Instant now) {
        this.state = MonitorState.ACTIVE;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getUrl() {
        return url;
    }

    public HttpMethod getMethod() {
        return method;
    }

    public int getExpectedStatus() {
        return expectedStatus;
    }

    public int getIntervalSeconds() {
        return intervalSeconds;
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public MonitorState getState() {
        return state;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
