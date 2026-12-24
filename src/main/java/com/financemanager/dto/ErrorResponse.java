package com.financemanager.dto;

/** Body returned with every 4xx and 5xx status. */
public record ErrorResponse(int status, String error, String message) {
}
