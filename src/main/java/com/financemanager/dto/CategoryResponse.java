package com.financemanager.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.financemanager.entity.Category;
import com.financemanager.entity.CategoryType;

/**
 * A category as returned by the API. The specification calls the flag "isCustom" while the
 * provided test script reads "custom", so both are sent.
 */
public record CategoryResponse(Long id, String name, CategoryType type,
                               @JsonProperty("isCustom") boolean isCustom,
                               @JsonProperty("custom") boolean custom) {

    /** Converts an entity to its API form. */
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getType(), c.isCustom(), c.isCustom());
    }
}
