package com.example.catchweb3.dto;

public record JoinMessage(
        String type,
        String desiredRole,
        String displayName
) {}
