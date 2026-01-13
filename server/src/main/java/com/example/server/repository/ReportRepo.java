package com.example.server.repository;

import com.example.server.entity.Report;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReportRepo extends JpaRepository<Report, Long> {
    Optional<Report> findBySessionId(Long sessionId);
}
