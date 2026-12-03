package websocket.messages;

import chess.ChessGame;

public class LoadGameMessage extends ServerMessage {
    private final ChessGame game;
    private final ChessGame.TeamColor perspective;
    private final String whiteUsername;
    private final String blackUsername;

    public LoadGameMessage(ChessGame game, ChessGame.TeamColor perspective, String whiteUsername, String blackUsername) {
        super(ServerMessageType.LOAD_GAME);
        this.game = game;
        this.perspective = perspective;
        this.whiteUsername = whiteUsername;
        this.blackUsername = blackUsername;
    }

    public ChessGame getGame() {
        return game;
    }

    public ChessGame.TeamColor getPerspective() {
        return perspective;
    }

    public String getWhiteUsername() {
        return whiteUsername;
    }

    public String getBlackUsername() {
        return blackUsername;
    }
}
