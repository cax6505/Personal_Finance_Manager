package com.financemanager.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.financemanager.dto.CategoryTotal;
import com.financemanager.dto.GoalRequest;
import com.financemanager.dto.GoalResponse;
import com.financemanager.dto.GoalUpdateRequest;
import com.financemanager.entity.CategoryType;
import com.financemanager.entity.Goal;
import com.financemanager.entity.User;
import com.financemanager.exception.ApiException;
import com.financemanager.repository.GoalRepository;
import com.financemanager.repository.TransactionRepository;
import com.financemanager.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class GoalServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2025, 6, 15);
    private static final LocalDate START = LocalDate.of(2025, 1, 1);
    private static final LocalDate TARGET = LocalDate.of(2026, 1, 1);

    @Mock
    private GoalRepository goals;
    @Mock
    private TransactionRepository transactions;
    @Mock
    private UserRepository users;
    @Mock
    private User owner;

    private GoalService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2025-06-15T10:00:00Z"), ZoneOffset.UTC);
        service = new GoalService(goals, transactions, users, clock);
        lenient().when(owner.getId()).thenReturn(1L);
        lenient().when(goals.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void createDefaultsStartDateToToday() {
        GoalResponse created = service.create(1L, new GoalRequest("Trip", new BigDecimal("100"), TARGET, null));

        assertThat(created.startDate()).isEqualTo(TODAY);
        assertThat(created.currentProgress()).isEqualTo(BigDecimal.ZERO);
        assertThat(created.progressPercentage()).isZero();
        assertThat(created.remainingAmount()).isEqualTo(new BigDecimal("100.00"));
    }

    @Test
    void createRejectsInvalidDates() {
        assertStatus(HttpStatus.BAD_REQUEST,
                () -> service.create(1L, new GoalRequest("Trip", BigDecimal.TEN, TODAY, START)));
        assertStatus(HttpStatus.BAD_REQUEST,
                () -> service.create(1L, new GoalRequest("Trip", BigDecimal.TEN, TARGET, TARGET)));
    }

    @Test
    void progressIsIncomeMinusExpensesSinceStartDate() {
        when(goals.findById(5L)).thenReturn(Optional.of(goal("6000.00")));
        totals("1500.00", "500.00");

        GoalResponse goal = service.get(1L, 5L);

        assertThat(goal.currentProgress()).isEqualByComparingTo("1000");
        assertThat(goal.progressPercentage()).isEqualTo(16.67);
        assertThat(goal.remainingAmount()).isEqualByComparingTo("5000");
    }

    @Test
    void remainingAmountStopsAtZero() {
        when(goals.findByUserIdOrderById(1L)).thenReturn(List.of(goal("100.00")));
        totals("250.00", "0.00");

        GoalResponse goal = service.list(1L).goals().get(0);

        assertThat(goal.progressPercentage()).isEqualTo(250.0);
        assertThat(goal.remainingAmount()).isEqualByComparingTo("0");
    }

    @Test
    void updateChangesTargetAmountAndDate() {
        when(goals.findById(5L)).thenReturn(Optional.of(goal("100.00")));

        GoalResponse updated = service.update(1L, 5L,
                new GoalUpdateRequest(new BigDecimal("200"), TARGET.plusDays(1)));

        assertThat(updated.targetAmount()).isEqualTo(new BigDecimal("200.00"));
        assertThat(updated.targetDate()).isEqualTo(TARGET.plusDays(1));
    }

    @Test
    void updateWithoutFieldsChangesNothingAndPastDateIsRejected() {
        when(goals.findById(5L)).thenReturn(Optional.of(goal("100.00")));

        assertThat(service.update(1L, 5L, new GoalUpdateRequest(null, null)).targetDate()).isEqualTo(TARGET);
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.update(1L, 5L, new GoalUpdateRequest(null, TODAY)));
    }

    @Test
    void deleteChecksOwnership() {
        Goal goal = goal("100.00");
        when(goals.findById(5L)).thenReturn(Optional.of(goal));
        when(goals.findById(6L)).thenReturn(Optional.empty());

        assertStatus(HttpStatus.FORBIDDEN, () -> service.delete(2L, 5L));
        assertStatus(HttpStatus.NOT_FOUND, () -> service.delete(1L, 6L));
        service.delete(1L, 5L);
        verify(goals).delete(goal);
    }

    private Goal goal(String target) {
        return new Goal("Trip", new BigDecimal(target), TARGET, START, owner);
    }

    private void totals(String income, String expenses) {
        when(transactions.sumByCategory(1L, START, TODAY)).thenReturn(List.of(
                new CategoryTotal("Salary", CategoryType.INCOME, new BigDecimal(income)),
                new CategoryTotal("Food", CategoryType.EXPENSE, new BigDecimal(expenses))));
    }

    private static void assertStatus(HttpStatus status, Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(ApiException.class,
                ex -> assertThat(ex.getStatus()).isEqualTo(status));
    }
}
