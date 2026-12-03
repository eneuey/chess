package server;

import chess.ChessGame;
import io.javalin.websocket.WsMessageContext;

public record GameUser(
        String username,
        ChessGame.TeamColor perspective,
        boolean isPlayer,
        WsMessageContext ctx) {
}
