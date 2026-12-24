package com.financemanager.controller;

import com.financemanager.config.AuthenticatedUser;
import com.financemanager.dto.CategoryListResponse;
import com.financemanager.dto.CategoryRequest;
import com.financemanager.dto.CategoryResponse;
import com.financemanager.dto.MessageResponse;
import com.financemanager.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Category endpoints. */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    /** Lists default and custom categories. */
    @GetMapping
    public CategoryListResponse list(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.list(user.id());
    }

    /** Creates a custom category. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@AuthenticationPrincipal AuthenticatedUser user,
                                   @Valid @RequestBody CategoryRequest request) {
        return service.create(user.id(), request);
    }

    /** Deletes a custom category by name. */
    @DeleteMapping("/{name}")
    public MessageResponse delete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String name) {
        service.delete(user.id(), name);
        return new MessageResponse("Category deleted successfully");
    }
}
