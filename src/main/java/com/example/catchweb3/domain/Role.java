package com.example.catchweb3.domain;

public enum Role {
    H, V;

    public boolean isHorizontal() {
        return this == H;
    }

    public boolean isVertical() {
        return this == V;
    }
}
