package com.financemanager.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.financemanager.dto.TransactionRequest;
import com.financemanager.dto.TransactionResponse;
import com.financemanager.dto.TransactionUpdateRequest;
import com.financemanager.entity.Category;
import com.financemanager.entity.CategoryType;
import com.financemanager.entity.Transaction;
import com.financemanager.entity.User;
import com.financemanager.exception.ApiException;
import com.financemanager.repository.CategoryRepository;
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
class TransactionServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2025, 6, 15);

    @Mock
    private TransactionRepository transactions;
    @Mock
    private CategoryRepository categories;
    @Mock
    private UserRepository users;
    @Mock
    private User owner;

    private final Category salary = new Category("Salary", CategoryType.INCOME, null);
    private final Category food = new Category("Food", CategoryType.EXPENSE, null);
    private TransactionService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2025-06-15T10:00:00Z"), ZoneOffset.UTC);
        service = new TransactionService(transactions, categories, users, clock);
        lenient().when(owner.getId()).thenReturn(1L);
    }

    @Test
    void createAcceptsTodayAndTakesTypeFromCategory() {
        when(categories.findVisibleByName(1L, "Salary")).thenReturn(Optional.of(salary));
        when(transactions.save(any())).thenAnswer(call -> call.getArgument(0));

        TransactionResponse created = service.create(1L,
                new TransactionRequest(new BigDecimal("5000"), TODAY, "Salary", "June"));

        assertThat(created.type()).isEqualTo(CategoryType.INCOME);
        assertThat(created.amount()).isEqualTo(new BigDecimal("5000.00"));
    }

    @Test
    void createRejectsFutureDate() {
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.create(1L,
                new TransactionRequest(BigDecimal.TEN, TODAY.plusDays(1), "Salary", null)));
    }

    @Test
    void createRejectsUnknownCategory() {
        when(categories.findVisibleByName(1L, "Nope")).thenReturn(Optional.empty());

        assertStatus(HttpStatus.BAD_REQUEST, () -> service.create(1L,
                new TransactionRequest(BigDecimal.TEN, TODAY, "Nope", null)));
    }

    @Test
    void listReturnsMatchesAndRejectsReversedRange() {
        when(transactions.search(1L, null, null, null, null, null)).thenReturn(List.of(existing()));

        assertThat(service.list(1L, null, null, null, null, null).transactions()).hasSize(1);
        assertStatus(HttpStatus.BAD_REQUEST,
                () -> service.list(1L, TODAY, TODAY.minusDays(1), null, null, null));
    }

    @Test
    void updateChangesOnlyGivenFields() {
        when(transactions.findById(7L)).thenReturn(Optional.of(existing()));

        TransactionResponse updated = service.update(1L, 7L,
                new TransactionUpdateRequest(new BigDecimal("20"), null, null));

        assertThat(updated.amount()).isEqualTo(new BigDecimal("20.00"));
        assertThat(updated.category()).isEqualTo("Salary");
        assertThat(updated.description()).isEqualTo("Old");
        assertThat(updated.date()).isEqualTo(TODAY);
    }

    @Test
    void updateCanChangeCategoryAndDescription() {
        when(transactions.findById(7L)).thenReturn(Optional.of(existing()));
        when(categories.findVisibleByName(1L, "Food")).thenReturn(Optional.of(food));

        TransactionResponse updated = service.update(1L, 7L, new TransactionUpdateRequest(null, "Food", "New"));

        assertThat(updated.type()).isEqualTo(CategoryType.EXPENSE);
        assertThat(updated.description()).isEqualTo("New");
    }

    @Test
    void deleteRemovesOwnTransaction() {
        Transaction transaction = existing();
        when(transactions.findById(7L)).thenReturn(Optional.of(transaction));

        service.delete(1L, 7L);

        verify(transactions).delete(transaction);
    }

    @Test
    void deleteRejectsMissingAndForeignTransactions() {
        when(transactions.findById(7L)).thenReturn(Optional.of(existing()));
        when(transactions.findById(8L)).thenReturn(Optional.empty());

        assertStatus(HttpStatus.FORBIDDEN, () -> service.delete(2L, 7L));
        assertStatus(HttpStatus.NOT_FOUND, () -> service.delete(1L, 8L));
        verify(transactions, never()).delete(any());
    }

    private Transaction existing() {
        return new Transaction(new BigDecimal("10.00"), TODAY, "Old", salary, owner);
    }

    private static void assertStatus(HttpStatus status, Runnable action) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(ApiException.class,
                ex -> assertThat(ex.getStatus()).isEqualTo(status));
    }
}
