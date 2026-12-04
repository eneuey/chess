package service;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import dataaccess.*;
import dataaccess.sql.SQLAuthDAO;
import dataaccess.sql.SQLGameDAO;
import dataaccess.sql.SQLUserDAO;
import exception.DataAccessException;
import model.GameData;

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

    public GameData getGameData(int gameID) throws DataAccessException {
        return gameStorage.getGame(gameID);
    }

    public ChessGame.TeamColor getPerspective(int gameID, String authToken) throws DataAccessException {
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

    public void makeMove(Integer gameID, String authToken, ChessMove move) throws DataAccessException, InvalidMoveException {
        GameData currentGameData = gameStorage.getGame(gameID);
        ChessGame game = currentGameData.game();
        if(!isPlayer(gameID, authToken)) {
            throw new InvalidMoveException("Active user not in game");
        }
        ChessGame.TeamColor playerColor = getPerspective(gameID, authToken);
        ChessGame.TeamColor pieceColor = game.getBoard().getPiece(move.getStartPosition()).getTeamColor();
        if(playerColor != pieceColor) {
            throw new InvalidMoveException("Wrong piece color");
        }
        game.makeMove(move);
        GameData updatedGameData = new GameData(gameID, currentGameData.whiteUsername(),
                currentGameData.blackUsername(), currentGameData.gameName(), game);
        gameStorage.updateGame(gameID, updatedGameData);
    }

    public void resign(int gameID, String authToken) throws Exception {
        GameData currentGameData = gameStorage.getGame(gameID);
        ChessGame game = currentGameData.game();
        if(!isPlayer(gameID, authToken)) {
            throw new InvalidMoveException("Active user not in game");
        }
        if(game.getResignationColor() != null) {
            String playerColor = (game.getResignationColor() == ChessGame.TeamColor.WHITE)
                    ? "White"
                    : "Black";
            throw new InvalidMoveException(String.format("Game is over. %s resigned", playerColor));
        }
        ChessGame.TeamColor resignationColor = getPerspective(gameID, authToken);
        game.resign(resignationColor);
        GameData updatedGameData = new GameData(gameID, currentGameData.whiteUsername(),
                currentGameData.blackUsername(), currentGameData.gameName(), game);
        gameStorage.updateGame(gameID, updatedGameData);

    }

    public boolean isPlayer(Integer gameID, String authToken) throws DataAccessException {
        GameData gameData = gameStorage.getGame(gameID);
        String username = getUsername(authToken);
        return Objects.equals(gameData.whiteUsername(), username) || Objects.equals(gameData.blackUsername(), username);
    }
}
