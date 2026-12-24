package com.financemanager.controller;

import com.financemanager.config.AuthenticatedUser;
import com.financemanager.dto.MessageResponse;
import com.financemanager.dto.TransactionListResponse;
import com.financemanager.dto.TransactionRequest;
import com.financemanager.dto.TransactionResponse;
import com.financemanager.dto.TransactionUpdateRequest;
import com.financemanager.entity.CategoryType;
import com.financemanager.service.TransactionService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Transaction endpoints. */
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    /** Creates a transaction. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse create(@AuthenticationPrincipal AuthenticatedUser user,
                                      @Valid @RequestBody TransactionRequest request) {
        return service.create(user.id(), request);
    }

    /** Lists transactions, optionally filtered by date range, category (id or name) and type. */
    @GetMapping
    public TransactionListResponse list(@AuthenticationPrincipal AuthenticatedUser user,
                                        @RequestParam(required = false) LocalDate startDate,
                                        @RequestParam(required = false) LocalDate endDate,
                                        @RequestParam(required = false) Long categoryId,
                                        @RequestParam(required = false) String category,
                                        @RequestParam(required = false) CategoryType type) {
        return service.list(user.id(), startDate, endDate, categoryId, category, type);
    }

    /** Updates amount, category or description. */
    @PutMapping("/{id}")
    public TransactionResponse update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                      @Valid @RequestBody TransactionUpdateRequest request) {
        return service.update(user.id(), id, request);
    }

    /** Deletes a transaction. */
    @DeleteMapping("/{id}")
    public MessageResponse delete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        service.delete(user.id(), id);
        return new MessageResponse("Transaction deleted successfully");
    }
}
