package com.financemanager.dto;

import java.util.List;

/** Body of GET /api/goals. */
public record GoalListResponse(List<GoalResponse> goals) {
}
