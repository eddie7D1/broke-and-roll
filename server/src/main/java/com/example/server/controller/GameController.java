package com.example.server.controller;

import com.example.server.dto.ChooseTurnRequest;
import com.example.server.dto.ReportView;
import com.example.server.dto.TurnOutcome;
import com.example.server.dto.TxnView;
import com.example.server.entity.User;
import com.example.server.repository.TxnRepo;
import com.example.server.repository.UserRepo;
import com.example.server.service.GameService;
import com.example.server.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
public class GameController {

    private final GameService gameService;
    private final TxnRepo txnRepo;
    private final ReportService reportService;
    private final UserRepo userRepo;

    public GameController(GameService gameService, TxnRepo txnRepo, ReportService reportService, UserRepo userRepo) {
        this.gameService = gameService;
        this.txnRepo = txnRepo;
        this.reportService = reportService;
        this.userRepo = userRepo;
    }

    @PostMapping("/turn/choose")
    public TurnOutcome choose(@Valid @RequestBody ChooseTurnRequest req, Principal principal) {
        User u = userRepo.findByUsername(principal.getName()).orElseThrow();
        return gameService.choose(req.sessionId(), u.getId(), req.actionCode());
    }

    @GetMapping("/transactions")
    public List<TxnView> txns(@RequestParam Long sessionId, Principal principal) {
        User u = userRepo.findByUsername(principal.getName()).orElseThrow();

        // ownership check
        gameService.assertSessionOwnedByUser(sessionId, u.getId());

        return txnRepo.findBySessionIdOrderByTimeAsc(sessionId).stream()
                .map(t -> new TxnView(
                        t.getId(),
                        t.getSession().getId(),
                        t.getCategory().getName(),
                        t.getAmount(),
                        t.getDescription(),
                        t.getTime()
                ))
                .toList();
    }

    @GetMapping("/reports/session/{id}")
    public ReportView report(@PathVariable("id") Long sessionId, Principal principal) {
        User u = userRepo.findByUsername(principal.getName()).orElseThrow();

        // ownership check
        gameService.assertSessionOwnedByUser(sessionId, u.getId());

        var r = reportService.generateForSession(sessionId);
        return new ReportView(
                r.getId(),
                r.getSession().getId(),
                r.getPersonaType(),
                r.getSummaryText()
        );
    }
}
