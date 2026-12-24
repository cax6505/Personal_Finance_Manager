package com.financemanager.service;

import com.financemanager.dto.CategoryListResponse;
import com.financemanager.dto.CategoryRequest;
import com.financemanager.dto.CategoryResponse;
import com.financemanager.entity.Category;
import com.financemanager.exception.ApiException;
import com.financemanager.repository.CategoryRepository;
import com.financemanager.repository.TransactionRepository;
import com.financemanager.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Manages default and custom categories. */
@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categories;
    private final TransactionRepository transactions;
    private final UserRepository users;

    public CategoryService(CategoryRepository categories, TransactionRepository transactions, UserRepository users) {
        this.categories = categories;
        this.transactions = transactions;
        this.users = users;
    }

    /** Lists the default categories and the user's own. */
    @Transactional(readOnly = true)
    public CategoryListResponse list(Long userId) {
        return new CategoryListResponse(
                categories.findAllVisibleTo(userId).stream().map(CategoryResponse::from).toList());
    }

    /** Creates a custom category. The name may not match a default or existing one, ignoring case. */
    public CategoryResponse create(Long userId, CategoryRequest request) {
        String name = request.name().trim();
        if (categories.findVisibleByName(userId, name).isPresent()) {
            throw ApiException.conflict("Category '" + name + "' already exists");
        }
        Category category = new Category(name, request.type(), users.getReferenceById(userId));
        return CategoryResponse.from(categories.save(category));
    }

    /** Deletes a custom category that no transaction uses. */
    public void delete(Long userId, String name) {
        Category category = categories.findVisibleByName(userId, name)
                .orElseThrow(() -> ApiException.notFound("Category '" + name + "' not found"));
        if (!category.isCustom()) {
            throw ApiException.forbidden("Default categories cannot be deleted");
        }
        if (transactions.existsByCategoryId(category.getId())) {
            throw ApiException.badRequest("Category '" + category.getName() + "' is used by transactions and cannot be deleted");
        }
        categories.delete(category);
    }
}
