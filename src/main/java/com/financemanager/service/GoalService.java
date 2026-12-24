package com.financemanager.service;

import com.financemanager.dto.CategoryTotal;
import com.financemanager.dto.GoalListResponse;
import com.financemanager.dto.GoalRequest;
import com.financemanager.dto.GoalResponse;
import com.financemanager.dto.GoalUpdateRequest;
import com.financemanager.entity.Goal;
import com.financemanager.exception.ApiException;
import com.financemanager.repository.GoalRepository;
import com.financemanager.repository.TransactionRepository;
import com.financemanager.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Manages savings goals and works out their progress. */
@Service
@Transactional
public class GoalService {

    private final GoalRepository goals;
    private final TransactionRepository transactions;
    private final UserRepository users;
    private final Clock clock;

    public GoalService(GoalRepository goals, TransactionRepository transactions, UserRepository users, Clock clock) {
        this.goals = goals;
        this.transactions = transactions;
        this.users = users;
        this.clock = clock;
    }

    /** Creates a goal. The start date defaults to today. */
    public GoalResponse create(Long userId, GoalRequest request) {
        LocalDate startDate = request.startDate() != null ? request.startDate() : LocalDate.now(clock);
        checkDates(startDate, request.targetDate());
        Goal goal = new Goal(request.goalName().trim(), request.targetAmount().setScale(2, RoundingMode.UNNECESSARY),
                request.targetDate(), startDate, users.getReferenceById(userId));
        return withProgress(userId, goals.save(goal));
    }

    /** Lists the user's goals. */
    @Transactional(readOnly = true)
    public GoalListResponse list(Long userId) {
        return new GoalListResponse(
                goals.findByUserIdOrderById(userId).stream().map(goal -> withProgress(userId, goal)).toList());
    }

    /** Returns one goal. */
    @Transactional(readOnly = true)
    public GoalResponse get(Long userId, Long id) {
        return withProgress(userId, findOwned(userId, id));
    }

    /** Changes the target amount and/or target date. */
    public GoalResponse update(Long userId, Long id, GoalUpdateRequest request) {
        Goal goal = findOwned(userId, id);
        if (request.targetDate() != null) {
            checkDates(goal.getStartDate(), request.targetDate());
            goal.setTargetDate(request.targetDate());
        }
        if (request.targetAmount() != null) {
            goal.setTargetAmount(request.targetAmount().setScale(2, RoundingMode.UNNECESSARY));
        }
        return withProgress(userId, goal);
    }

    /** Deletes a goal. */
    public void delete(Long userId, Long id) {
        goals.delete(findOwned(userId, id));
    }

    private void checkDates(LocalDate startDate, LocalDate targetDate) {
        if (!targetDate.isAfter(LocalDate.now(clock))) {
            throw ApiException.badRequest("Target date must be in the future");
        }
        if (!startDate.isBefore(targetDate)) {
            throw ApiException.badRequest("Start date must be before the target date");
        }
    }

    private Goal findOwned(Long userId, Long id) {
        Goal goal = goals.findById(id).orElseThrow(() -> ApiException.notFound("Goal not found"));
        if (!goal.getUser().getId().equals(userId)) {
            throw ApiException.forbidden("You do not have access to this goal");
        }
        return goal;
    }

    private GoalResponse withProgress(Long userId, Goal goal) {
        BigDecimal progress = CategoryTotal.net(
                transactions.sumByCategory(userId, goal.getStartDate(), LocalDate.now(clock)));
        return GoalResponse.from(goal, progress);
    }
}
