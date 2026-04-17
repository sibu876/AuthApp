package com.example.Authapp.dto;

public record LoginRequest(
        String email,
        String password
) {
}
