package com.financemanager.service;

import com.financemanager.dto.TransactionListResponse;
import com.financemanager.dto.TransactionRequest;
import com.financemanager.dto.TransactionResponse;
import com.financemanager.dto.TransactionUpdateRequest;
import com.financemanager.entity.Category;
import com.financemanager.entity.CategoryType;
import com.financemanager.entity.Transaction;
import com.financemanager.exception.ApiException;
import com.financemanager.repository.CategoryRepository;
import com.financemanager.repository.TransactionRepository;
import com.financemanager.repository.UserRepository;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates, lists, updates and deletes transactions. */
@Service
@Transactional
public class TransactionService {

    private final TransactionRepository transactions;
    private final CategoryRepository categories;
    private final UserRepository users;
    private final Clock clock;

    public TransactionService(TransactionRepository transactions, CategoryRepository categories,
                              UserRepository users, Clock clock) {
        this.transactions = transactions;
        this.categories = categories;
        this.users = users;
        this.clock = clock;
    }

    /** Records a new transaction dated today or earlier. */
    public TransactionResponse create(Long userId, TransactionRequest request) {
        if (request.date().isAfter(LocalDate.now(clock))) {
            throw ApiException.badRequest("Date cannot be in the future");
        }
        Transaction transaction = new Transaction(
                request.amount().setScale(2, RoundingMode.UNNECESSARY), request.date(), request.description(),
                findCategory(userId, request.category()), users.getReferenceById(userId));
        return TransactionResponse.from(transactions.save(transaction));
    }

    /** Lists the user's transactions, newest first. Any filter may be null. */
    @Transactional(readOnly = true)
    public TransactionListResponse list(Long userId, LocalDate startDate, LocalDate endDate,
                                        Long categoryId, String category, CategoryType type) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw ApiException.badRequest("startDate cannot be after endDate");
        }
        return new TransactionListResponse(
                transactions.search(userId, startDate, endDate, categoryId, category, type).stream()
                        .map(TransactionResponse::from).toList());
    }

    /** Changes the fields present in the request. The date always stays the same. */
    public TransactionResponse update(Long userId, Long id, TransactionUpdateRequest request) {
        Transaction transaction = findOwned(userId, id);
        if (request.amount() != null) {
            transaction.setAmount(request.amount().setScale(2, RoundingMode.UNNECESSARY));
        }
        if (request.category() != null) {
            transaction.setCategory(findCategory(userId, request.category()));
        }
        if (request.description() != null) {
            transaction.setDescription(request.description());
        }
        return TransactionResponse.from(transaction);
    }

    /** Deletes a transaction, which also removes it from goals and reports. */
    public void delete(Long userId, Long id) {
        transactions.delete(findOwned(userId, id));
    }

    private Transaction findOwned(Long userId, Long id) {
        Transaction transaction = transactions.findById(id)
                .orElseThrow(() -> ApiException.notFound("Transaction not found"));
        if (!transaction.getUser().getId().equals(userId)) {
            throw ApiException.forbidden("You do not have access to this transaction");
        }
        return transaction;
    }

    private Category findCategory(Long userId, String name) {
        return categories.findVisibleByName(userId, name.trim())
                .orElseThrow(() -> ApiException.badRequest("Category '" + name + "' does not exist"));
    }
}
