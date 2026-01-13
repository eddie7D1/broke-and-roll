package com.example.server.service;

import com.example.server.dto.TurnOutcome;
import com.example.server.entity.Category;
import com.example.server.entity.GameSession;
import com.example.server.entity.Txn;
import com.example.server.entity.enums.CategoryType;
import com.example.server.entity.enums.RiskLevel;
import com.example.server.repository.CategoryRepo;
import com.example.server.repository.SessionRepo;
import com.example.server.repository.TxnRepo;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class GameService {

    private final SessionRepo sessionRepo;
    private final CategoryRepo categoryRepo;
    private final TxnRepo txnRepo;

    public GameService(SessionRepo sessionRepo, CategoryRepo categoryRepo, TxnRepo txnRepo) {
        this.sessionRepo = sessionRepo;
        this.categoryRepo = categoryRepo;
        this.txnRepo = txnRepo;
    }

    /**
     * Ensures session exists AND belongs to the given user.
     */
    public GameSession assertSessionOwnedByUser(Long sessionId, Long userId) {
        return sessionRepo.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found for this user"));
    }

    /**
     * Process one game turn.
     */
    @Transactional
    public TurnOutcome choose(Long sessionId, Long userId, String actionCode) {
        GameSession session = assertSessionOwnedByUser(sessionId, userId);

        switch (actionCode) {
            case "TRAIN_TICKET" ->
                    applyExpense(session, "Travel", 80, "Train ticket Timișoara → Cluj");

            case "CHEAP_FOOD" ->
                    applyExpense(session, "Food", 25, "Cheap food on the road");

            case "FANCY_MEAL" ->
                    applyExpense(session, "Food", 90, "Fancy meal near venue");

            case "HOSTEL" ->
                    applyExpense(session, "Accommodation", 120, "Hostel night");

            case "AIRBNB" ->
                    applyExpense(session, "Accommodation", 260, "Airbnb night");

            case "GAMBLE_SMALL" -> {
                applyExpense(session, "Risky Spending", 50, "Small gamble");
                bumpRisk(session);
            }

            case "GAMBLE_BIG" -> {
                applyExpense(session, "Risky Spending", 200, "Big gamble");
                bumpRisk(session);
                bumpRisk(session);
            }

            default -> throw new IllegalArgumentException("Unknown actionCode: " + actionCode);
        }

        session.setTurnIndex(session.getTurnIndex() + 1);
        sessionRepo.save(session);

        return new TurnOutcome(
                session.getCurrentBalance(),
                "Turn processed: " + actionCode
        );
    }

    private void applyExpense(GameSession session, String categoryName, long amount, String description) {
        Category category = categoryRepo.findByName(categoryName)
                .orElseThrow(() -> new IllegalStateException("Missing category: " + categoryName));

        if (category.getType() != CategoryType.EXPENSE) {
            throw new IllegalStateException("Category must be EXPENSE: " + categoryName);
        }

        session.setCurrentBalance(session.getCurrentBalance() - amount);
        txnRepo.save(new Txn(session, category, amount, description));
    }

    private void bumpRisk(GameSession session) {
        if (session.getRiskLevel() == RiskLevel.LOW) {
            session.setRiskLevel(RiskLevel.MEDIUM);
        } else if (session.getRiskLevel() == RiskLevel.MEDIUM) {
            session.setRiskLevel(RiskLevel.HIGH);
        }
    }
}
