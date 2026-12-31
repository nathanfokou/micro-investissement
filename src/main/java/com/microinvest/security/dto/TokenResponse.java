package com.microinvest.security.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {}
