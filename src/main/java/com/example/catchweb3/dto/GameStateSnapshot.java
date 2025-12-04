package com.example.catchweb3.dto;

import com.example.catchweb3.domain.GameStatus;
import com.example.catchweb3.domain.Role;

public record GameStateSnapshot(
        GameStatus status,
        Role turn,
        int scoreH,
        int scoreV,
        String[][] board, // "E","H","V","HX","VX" (compatível com o front)
        int version,
        Role winner // null se não houver vencedor ou se empate
) {}
