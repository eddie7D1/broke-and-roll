package com.example.server.repository;

import com.example.server.entity.Scenario;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScenarioRepo extends JpaRepository<Scenario, Long> { }
