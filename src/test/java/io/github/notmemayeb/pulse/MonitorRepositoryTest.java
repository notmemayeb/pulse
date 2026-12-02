package io.github.notmemayeb.pulse;

import io.github.notmemayeb.pulse.models.HttpMethod;
import io.github.notmemayeb.pulse.models.Monitor;
import io.github.notmemayeb.pulse.models.MonitorState;
import io.github.notmemayeb.pulse.repositories.MonitorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
public class MonitorRepositoryTest {
    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Autowired
    MonitorRepository repository;
    @Autowired TestEntityManager em;

    @Test
    void savesAndLoadsAllFields() {
        Monitor saved = repository.saveAndFlush(
                new Monitor("Example", "https://example.com", HttpMethod.HEAD, 204, 30, 1000, T0));
        em.clear(); // forget cached entities, so the next read really hits Postgres

        Monitor loaded = repository.findById(saved.getId()).orElseThrow();

        assertThat(loaded.getId()).isNotNull();
        assertThat(loaded.getMethod()).isEqualTo(HttpMethod.HEAD);
        assertThat(loaded.getState()).isEqualTo(MonitorState.ACTIVE);
        assertThat(loaded.getIntervalSeconds()).isEqualTo(30);
        assertThat(loaded.getCreatedAt()).isEqualTo(T0);
    }

    @Test
    void databaseRejectsIntervalOutOfRange() {
        Monitor tooFast = new Monitor("Example", "https://example.com", HttpMethod.GET, 200, 5, 5000, T0);

        assertThatThrownBy(() -> repository.saveAndFlush(tooFast))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("monitor_interval_seconds_chk");
    }
}
