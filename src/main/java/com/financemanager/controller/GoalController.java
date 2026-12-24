package com.financemanager.controller;

import com.financemanager.config.AuthenticatedUser;
import com.financemanager.dto.GoalListResponse;
import com.financemanager.dto.GoalRequest;
import com.financemanager.dto.GoalResponse;
import com.financemanager.dto.GoalUpdateRequest;
import com.financemanager.dto.MessageResponse;
import com.financemanager.service.GoalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Savings goal endpoints. */
@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GoalService service;

    public GoalController(GoalService service) {
        this.service = service;
    }

    /** Creates a goal. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GoalResponse create(@AuthenticationPrincipal AuthenticatedUser user,
                               @Valid @RequestBody GoalRequest request) {
        return service.create(user.id(), request);
    }

    /** Lists all goals with their progress. */
    @GetMapping
    public GoalListResponse list(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.list(user.id());
    }

    /** Returns one goal with its progress. */
    @GetMapping("/{id}")
    public GoalResponse get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return service.get(user.id(), id);
    }

    /** Updates the target amount or date. */
    @PutMapping("/{id}")
    public GoalResponse update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                               @Valid @RequestBody GoalUpdateRequest request) {
        return service.update(user.id(), id, request);
    }

    /** Deletes a goal. */
    @DeleteMapping("/{id}")
    public MessageResponse delete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        service.delete(user.id(), id);
        return new MessageResponse("Goal deleted successfully");
    }
}
