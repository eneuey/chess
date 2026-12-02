package service;

import chess.ChessGame;
import dataaccess.*;
import dataaccess.sql.SQLAuthDAO;
import dataaccess.sql.SQLGameDAO;
import dataaccess.sql.SQLUserDAO;
import exception.DataAccessException;
import exception.UnauthorizedException;
import io.javalin.websocket.WsMessageContext;
import model.GameData;
import websocket.commands.UserGameCommand;

import java.util.Objects;

public class WebSocketService {
    private final UserDAO userStorage;
    private final GameDAO gameStorage;
    private final AuthDAO authStorage;

    public WebSocketService() {
        userStorage = new SQLUserDAO();
        gameStorage = new SQLGameDAO();
        authStorage = new SQLAuthDAO();
    }

    public ChessGame getGame(int gameID) throws DataAccessException {
        return gameStorage.getGame(gameID).game();
    }

    public ChessGame.TeamColor getPlayerColor(int gameID, String authToken) throws Exception{
        assertValidAuth(authToken);
        String username = authStorage.getAuth(authToken).username();
        GameData gameData = gameStorage.getGame(gameID);
        if(gameData.whiteUsername().equals(username)) {
            return ChessGame.TeamColor.WHITE;
        }
        if(gameData.blackUsername().equals(username)) {
            return  ChessGame.TeamColor.BLACK;
        }
        throw new UnauthorizedException();
    }

    private void assertValidAuth(String authToken) throws Exception {
        if(authStorage.getAuth(authToken) == null) {
            throw new UnauthorizedException();
        }
    }
}
