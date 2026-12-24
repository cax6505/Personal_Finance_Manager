package com.financemanager.dto;

/** Result of a successful registration. */
public record RegisterResponse(String message, Long userId) {
}
