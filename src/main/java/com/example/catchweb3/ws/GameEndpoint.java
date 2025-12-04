package com.example.catchweb3.ws;


import com.example.catchweb3.domain.GameSession;
import com.example.catchweb3.domain.Role;
import com.example.catchweb3.dto.*;
import com.example.catchweb3.mapper.StateMapper;
import com.example.catchweb3.service.GameService;
import com.example.catchweb3.util.Broadcaster;
import com.example.catchweb3.util.Json;
import com.example.catchweb3.util.SessionRegistry;
import jakarta.websocket.*;
import jakarta.websocket.server.ServerEndpoint;
import org.springframework.stereotype.Component;

@Component
@ServerEndpoint("/ws/echo") // caminho do endpoint (ajuste para combinar com o front)
public class GameEndpoint {

    private static final GameService gameService = new GameService(new GameSession());

    @OnOpen
    public void onOpen(Session session) {
        SessionRegistry.add(session);
        Broadcaster.to(session, StateMapper.toMessage(gameService.snapshot()));
        Broadcaster.to(session, new EventMessage("EVENT", "Conectado. Escolha seu papel: H ou V."));
    }

    @OnClose
    public void onClose(Session session) {
        SessionRegistry.remove(session);
        // Opcional: liberar slot se desejar (não exigido pelos requisitos)
        // Podemos manter os slots ocupados até reset ou rejoin.
    }

    @OnError
    public void onError(Session session, Throwable t) {
        Broadcaster.to(session, new ErrorMessage("ERROR", "WS_ERROR", t.getMessage()));
    }

    // Recebe frames de texto (JSON) e despacha por "type"
    @OnMessage
    public void onMessage(Session session, String payload) {
        // Descobre o campo "type" rapidamente
        String type = extractType(payload);

        try {
            switch (type) {
                case "JOIN" -> handleJoin(session, Json.fromJson(payload, JoinMessage.class));
                case "RESET" -> handleReset(session);
                case "PLACE_BLOCK" -> handlePlace(session, Json.fromJson(payload, PlaceBlockMessage.class));
                default -> Broadcaster.to(session, new ErrorMessage("ERROR", "UNKNOWN_TYPE", "Tipo de mensagem inválido: " + type));
            }
        } catch (Exception ex) {
            Broadcaster.to(session, new ErrorMessage("ERROR", "UNEXPECTED", ex.getMessage()));
        }
    }

    // --- Handlers ---

    private void handleJoin(Session session, JoinMessage msg) {
        Role role = Role.valueOf(msg.desiredRole());
        String display = msg.displayName() == null ? role.toString() : msg.displayName();

        GameStateSnapshot s = gameService.join(role, session.getId(), display);

        // Mensagens de fluxo (b) e (c)
        switch (s.status()) {
            case WAITING -> Broadcaster.toAll(new EventMessage("EVENT", "Aguardando o próximo jogador para iniciar o jogo..."));
            case RUNNING -> Broadcaster.toAll(new EventMessage("EVENT", "Partida iniciada. Vez de " + s.turn()));
            default -> {}
        }

        // Broadcast do estado
        Broadcaster.toAll(StateMapper.toMessage(s));
    }

    private void handleReset(Session session) {
        GameStateSnapshot s = gameService.reset();
        Broadcaster.toAll(new EventMessage("EVENT", "Jogo reiniciado."));
        Broadcaster.toAll(StateMapper.toMessage(s));
    }

    private void handlePlace(Session session, PlaceBlockMessage msg) throws Exception {
        Role role = Role.valueOf(msg.role());
        int r = msg.cell().r();
        int c = msg.cell().c();

        GameStateSnapshot s = gameService.placeBlock(role, r, c);

        if (s.status().name().equals("RUNNING")) {
            Broadcaster.toAll(new EventMessage("EVENT", "Vez de " + s.turn()));
        } else if (s.status().name().equals("FINISHED")) {
            if (s.winner() != null) {
                Broadcaster.toAll(new EventMessage("EVENT", "Fim de jogo. Vencedor: " + s.winner()));
            } else {
                Broadcaster.toAll(new EventMessage("EVENT",
                        "Fim de jogo. Empate. (H: " + s.scoreH() + " | V: " + s.scoreV() + ")"));
            }
        }

        Broadcaster.toAll(StateMapper.toMessage(s));
    }

    // --- util simples para extrair "type" sem parse completo ---
    private String extractType(String json) {
        int idx = json.indexOf("\"type\"");
        if (idx < 0) return "";
        int colon = json.indexOf(':', idx);
        if (colon < 0) return "";
        int firstQuote = json.indexOf('"', colon + 1);
        int secondQuote = json.indexOf('"', firstQuote + 1);
        if (firstQuote < 0 || secondQuote < 0) return "";
        return json.substring(firstQuote + 1, secondQuote);
    }
}
