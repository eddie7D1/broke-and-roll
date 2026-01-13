package com.example.server.controller;

import com.example.server.dto.ScenarioView;
import com.example.server.dto.SessionView;
import com.example.server.dto.StartSessionRequest;
import com.example.server.dto.UserView;
import com.example.server.entity.GameSession;
import com.example.server.entity.Scenario;
import com.example.server.entity.User;
import com.example.server.repository.ScenarioRepo;
import com.example.server.repository.SessionRepo;
import com.example.server.repository.UserRepo;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/session")
public class SessionController {

    private final ScenarioRepo scenarioRepo;
    private final SessionRepo sessionRepo;
    private final UserRepo userRepo;

    public SessionController(ScenarioRepo scenarioRepo, SessionRepo sessionRepo, UserRepo userRepo) {
        this.scenarioRepo = scenarioRepo;
        this.sessionRepo = sessionRepo;
        this.userRepo = userRepo;
    }

    @PostMapping("/start")
    public SessionView start(@Valid @RequestBody StartSessionRequest req, Principal principal) {
        User u = userRepo.findByUsername(principal.getName()).orElseThrow();
        Scenario sc = scenarioRepo.findById(req.scenarioId()).orElseThrow();

        GameSession saved = sessionRepo.save(new GameSession(u, sc));

        return new SessionView(
                saved.getId(),
                new UserView(u.getId(), u.getUsername(), u.getEmail(), u.getRoles()),
                new ScenarioView(sc.getId(), sc.getName(), sc.getDescription(), sc.getInitialBalance()),
                saved.getCurrentBalance(),
                saved.getTurnIndex(),
                saved.getRiskLevel(),
                saved.getStartTime(),
                saved.getEndTime()
        );
    }
}
