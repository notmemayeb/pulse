package io.github.notmemayeb.pulse;

import io.github.notmemayeb.pulse.models.HttpMethod;
import io.github.notmemayeb.pulse.models.Monitor;
import io.github.notmemayeb.pulse.models.MonitorState;
import org.junit.jupiter.api.Test;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

public class MonitorTest {
    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant T1 = T0.plusSeconds(60);

    private Monitor newMonitor() {
        return new Monitor("Example", "https://example.com", HttpMethod.GET, 200, 60, 5000, T0);
    }

    @Test
    void newMonitorIsActiveWithBothTimestampsSet() {
        Monitor m = newMonitor();

        assertThat(m.getState()).isEqualTo(MonitorState.ACTIVE);
        assertThat(m.getCreatedAt()).isEqualTo(T0);
        assertThat(m.getUpdatedAt()).isEqualTo(T0);
    }

    @Test
    void pauseSetsPausedAndTouchesUpdatedAt() {
        Monitor m = newMonitor();

        m.pause(T1);

        assertThat(m.getState()).isEqualTo(MonitorState.PAUSED);
        assertThat(m.getUpdatedAt()).isEqualTo(T1);
        assertThat(m.getCreatedAt()).isEqualTo(T0); // must not change
    }

    @Test
    void resumeSetsActiveAgain() {
        Monitor m = newMonitor();
        m.pause(T1);

        m.resume(T1.plusSeconds(60));

        assertThat(m.getState()).isEqualTo(MonitorState.ACTIVE);
        assertThat(m.getUpdatedAt()).isEqualTo(T1.plusSeconds(60));
    }
}
