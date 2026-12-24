package com.financemanager.dto;

import com.financemanager.entity.Goal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** A savings goal with its calculated progress. */
public record GoalResponse(Long id, String goalName, BigDecimal targetAmount, LocalDate targetDate,
                           LocalDate startDate, BigDecimal currentProgress, double progressPercentage,
                           BigDecimal remainingAmount) {

    /**
     * Combines a goal with the net savings since its start date. The percentage is rounded to
     * two decimals, and the remaining amount stops at zero once the goal is reached.
     */
    public static GoalResponse from(Goal goal, BigDecimal progress) {
        BigDecimal target = goal.getTargetAmount();
        double percentage = progress.multiply(BigDecimal.valueOf(100))
                .divide(target, 2, RoundingMode.HALF_UP)
                .doubleValue();
        BigDecimal remaining = target.subtract(progress).max(BigDecimal.ZERO);
        return new GoalResponse(goal.getId(), goal.getGoalName(), target, goal.getTargetDate(),
                goal.getStartDate(), progress, percentage, remaining);
    }
}
