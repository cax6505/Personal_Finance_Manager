package com.financemanager.dto;

import com.financemanager.entity.CategoryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/categories. The name is later used in a URL (DELETE /api/categories/{name}),
 * so characters such as "/" and "%" are not allowed.
 */
public record CategoryRequest(
        @NotBlank(message = "Category name is required")
        @Size(max = 50, message = "Category name must be at most 50 characters")
        @Pattern(regexp = "\\s*[\\p{L}\\p{N}][\\p{L}\\p{M}\\p{N} _&'.-]*",
                message = "Category name must start with a letter or number and can only contain letters, numbers, spaces and _ & ' . -")
        String name,

        @NotNull(message = "Category type is required (INCOME or EXPENSE)")
        CategoryType type) {
}
