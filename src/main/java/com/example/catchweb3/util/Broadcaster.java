package com.example.catchweb3.util;

import jakarta.websocket.Session;

public final class Broadcaster {
    private Broadcaster(){}

    public static void toAll(Object msg) {
        String json = Json.toJson(msg);
        for (Session s : SessionRegistry.all()) {
            if (s.isOpen()) {
                try { s.getBasicRemote().sendText(json); }
                catch (Exception ignored) {}
            }
        }
    }

    public static void to(Session s, Object msg) {
        if (s == null || !s.isOpen()) return;
        try { s.getBasicRemote().sendText(Json.toJson(msg)); }
        catch (Exception ignored) {}
    }
}
