package com.example.catchweb3.dto;

public record PlaceBlockMessage(
        String type,        // "PLACE_BLOCK"
        String role,        // "H" | "V"
        Cell cell,          // { r, c }
        String clientMsgId  // opcional
) {
    public record Cell(int r, int c) {}
}
