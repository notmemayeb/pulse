package io.github.notmemayeb.pulse.repositories;

import io.github.notmemayeb.pulse.models.Monitor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MonitorRepository extends JpaRepository<Monitor, Long> { }
