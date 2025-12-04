package com.example.catchweb3.mapper;

import com.example.catchweb3.dto.GameStateSnapshot;
import com.example.catchweb3.dto.StateUpdateMessage;

public final class StateMapper {
    private StateMapper(){}

    public static StateUpdateMessage toMessage(GameStateSnapshot s) {
        return new StateUpdateMessage(
                "STATE_UPDATE",
                s.status(),
                s.turn(),
                new StateUpdateMessage.Scores(s.scoreH(), s.scoreV()),
                s.board(),
                s.version(),
                s.winner()
        );
    }
}
