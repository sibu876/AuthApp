package com.example.Authapp.dto;

import org.springframework.http.HttpStatusCode;

public record ErrorResponse(String message, HttpStatusCode code) {
}
