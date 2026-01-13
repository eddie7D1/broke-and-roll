package com.example.server.service;

import com.example.server.entity.GameSession;
import com.example.server.entity.Report;
import com.example.server.entity.Txn;
import com.example.server.entity.enums.CategoryType;
import com.example.server.entity.enums.PersonaType;
import com.example.server.entity.enums.RiskLevel;
import com.example.server.repository.ReportRepo;
import com.example.server.repository.SessionRepo;
import com.example.server.repository.TxnRepo;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReportService {

    private final TxnRepo txnRepo;
    private final ReportRepo reportRepo;
    private final SessionRepo sessionRepo;

    public ReportService(TxnRepo txnRepo, ReportRepo reportRepo, SessionRepo sessionRepo) {
        this.txnRepo = txnRepo;
        this.reportRepo = reportRepo;
        this.sessionRepo = sessionRepo;
    }

    @Transactional
    public Report generateForSession(Long sessionId) {
        GameSession s = sessionRepo.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found"));

        List<Txn> txns = txnRepo.findBySessionIdOrderByTimeAsc(sessionId);

        long totalExpense = 0;
        long riskyExpense = 0;

        for (Txn t : txns) {
            if (t.getCategory().getType() == CategoryType.EXPENSE) {
                totalExpense += t.getAmount();
                if ("Risky Spending".equalsIgnoreCase(t.getCategory().getName())) {
                    riskyExpense += t.getAmount();
                }
            }
        }

        PersonaType persona;
        if (riskyExpense >= 200 || s.getRiskLevel() == RiskLevel.HIGH) persona = PersonaType.RISK_TAKER;
        else if (totalExpense <= (s.getScenario().getInitialBalance() * 0.4)) persona = PersonaType.SAVER;
        else if (totalExpense >= (s.getScenario().getInitialBalance() * 0.9)) persona = PersonaType.SPENDER;
        else persona = PersonaType.BALANCED;

        String summary = "Spent total=" + totalExpense +
                ", risky=" + riskyExpense +
                ", riskLevel=" + s.getRiskLevel() +
                ", finalBalance=" + s.getCurrentBalance() +
                ", persona=" + persona;

        // Update existing report if present; otherwise create new
        return reportRepo.findBySessionId(sessionId)
                .map(existing -> {
                    existing.setPersonaType(persona);
                    existing.setSummaryText(summary);
                    return reportRepo.save(existing);
                })
                .orElseGet(() -> reportRepo.save(new Report(s, persona, summary)));
    }
}
