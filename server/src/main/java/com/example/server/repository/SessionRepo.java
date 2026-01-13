package com.example.server.repository;

import com.example.server.entity.GameSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SessionRepo extends JpaRepository<GameSession, Long> {
    List<GameSession> findByUserId(Long userId);
    Optional<GameSession> findByIdAndUserId(Long id, Long userId);
}
