package com.example.catchweb3.dto;

import com.example.catchweb3.domain.GameStatus;
import com.example.catchweb3.domain.Role;

public record StateUpdateMessage(
        String type,        // "STATE_UPDATE"
        GameStatus status,
        Role turn,
        Scores scores,
        String[][] board,   // "E","H","V","HX","VX"
        int version,
        Role winner         // null se empate/sem vencedor
) {
    public record Scores(int H, int V) {}
}
