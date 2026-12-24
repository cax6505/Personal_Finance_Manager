package com.financemanager.dto;

import java.util.List;

/** Body of GET /api/categories. */
public record CategoryListResponse(List<CategoryResponse> categories) {
}
