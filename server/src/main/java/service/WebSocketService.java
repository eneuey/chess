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

    public ChessGame.TeamColor getPlayerColor(int gameID, String authToken) throws DataAccessException {
        String username = authStorage.getAuth(authToken).username();
        GameData gameData = gameStorage.getGame(gameID);
        if(Objects.equals(gameData.blackUsername(), username)) {
            return ChessGame.TeamColor.BLACK;
        }
        else {
            return ChessGame.TeamColor.WHITE;
        }
    }

    public String getUsername(String authToken) throws DataAccessException {
        return authStorage.getAuth(authToken).username();
    }

    public void removePlayerFromGame(Integer gameID, String authToken) throws DataAccessException {
        String username = authStorage.getAuth(authToken).username();
        GameData currentGameData = gameStorage.getGame(gameID);
        if(Objects.equals(currentGameData.whiteUsername(), username)) {
            GameData updatedGameData = new GameData(gameID, null, currentGameData.blackUsername(),
                    currentGameData.gameName(), currentGameData.game());
            gameStorage.updateGame(gameID, updatedGameData);
        }
        if(Objects.equals(currentGameData.blackUsername(), username)) {
            GameData updatedGameData = new GameData(gameID, currentGameData.whiteUsername(), null,
                    currentGameData.gameName(), currentGameData.game());
            gameStorage.updateGame(gameID, updatedGameData);
        }
    }
}
