package service;

import chess.ChessGame;
import dataaccess.*;
import dataaccess.sql.*;
import exception.*;
import model.*;
import org.mindrot.jbcrypt.BCrypt;
import result.*;
import server.request.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.UUID;

public class HttpService {
    private final UserDAO userStorage;
    private final GameDAO gameStorage;
    private final AuthDAO authStorage;
    private int gameIDCounter;

    public HttpService() {
        userStorage = new SQLUserDAO();
        gameStorage = new SQLGameDAO();
        authStorage = new SQLAuthDAO();
        try {
            gameIDCounter = gameStorage.getGameCount();
        } catch (Exception ex) {
            gameIDCounter = 0;
        }
    }

    public void clear() throws Exception {
        userStorage.clear();
        gameStorage.clear();
        authStorage.clear();
    }

    public Result register(RegisterRequest request) throws Exception {
        String username = request.username();
        assertNotNull(username, request.email(), request.password());
        assertUsernameAvailable(username);
        String hashedPassword = BCrypt.hashpw(request.password(), BCrypt.gensalt());
        userStorage.createUser(new UserData(username, hashedPassword, request.email()));
        String authToken = generateAuthToken();
        authStorage.createAuth(new AuthData(authToken, request.username()));
        return new AuthenticationResult(username, authToken);
    }

    public Result login(LoginRequest request) throws Exception {
        String username = request.username();
        assertNotNull(username, request.password());
        assertUserExists(username);
        assertCorrectPassword(request.password(), userStorage.getUser(username).password());
        String authToken = generateAuthToken();
        authStorage.createAuth(new AuthData(authToken, username));
        return new AuthenticationResult(username, authToken);
    }

    public void logout(String authToken) throws Exception {
        assertValidAuth(authToken);
        authStorage.deleteAuth(authToken);
    }

    public Result listGames(String authToken) throws Exception {
        assertValidAuth(authToken);
        Collection<GameDataResponse> gameList = convertGameDataToGameDataResponse(gameStorage.listGames());
        return new ListGamesResult(gameList);
    }

    public Result createGame(CreateGameRequest request, String authToken) throws Exception {
        String gameName = request.gameName();
        assertNotNull(gameName);
        assertValidAuth(authToken);
        GameData gameData = new GameData(generateGameID(),null, null, gameName, new ChessGame());
        gameStorage.createGame(gameData);
        return new CreateGameResult(gameIDCounter);
    }

    public void joinGame(JoinGameRequest request, String authToken) throws Exception {
        ChessGame.TeamColor playerColor = request.playerColor();
        int gameID = request.gameID();
        GameData gameData = gameStorage.getGame(gameID);
        assertValidGameID(gameID);
        assertDataNotNull(playerColor);
        assertValidAuth(authToken);
        String username = authStorage.getAuth(authToken).username();
        addPlayerToGame(gameData, username, playerColor);
    }

    private void addPlayerToGame(GameData gameData, String username, ChessGame.TeamColor playerColor) throws Exception {
        boolean joiningAsWhite = playerColor == ChessGame.TeamColor.WHITE;
        String playerAssignedToDesiredColor = joiningAsWhite
                ? gameData.whiteUsername()
                : gameData.blackUsername();
        if (playerAssignedToDesiredColor != null) {
            throw new AlreadyTakenException();
        }
        GameData updatedGameData = new GameData(
                gameData.gameID(),
                joiningAsWhite ? username : gameData.whiteUsername(),
                joiningAsWhite ? gameData.blackUsername() : username,
                gameData.gameName(),
                gameData.game());
        gameStorage.updateGame(gameData.gameID(), updatedGameData);
    }

    private Collection<GameDataResponse> convertGameDataToGameDataResponse(Collection<GameData> gameDataList) {
        Collection<GameDataResponse> output = new ArrayList<>();
        for(GameData gameData : gameDataList) {
            output.add(new GameDataResponse(gameData.gameID(), gameData.whiteUsername(), gameData.blackUsername(), gameData.gameName()));
        }
        return output;
    }

    private String generateAuthToken() {
        return UUID.randomUUID().toString();
    }

    private int generateGameID() {
        gameIDCounter++;
        return gameIDCounter;
    }

    private void assertNotNull(String... inputs) throws Exception {
        for(String input : inputs) {
            if(input == null) {
                throw new BadRequestException();
            }
        }
    }

    private void assertUsernameAvailable(String username) throws Exception {
        if(userStorage.getUser(username) != null) {
            throw new AlreadyTakenException();
        }
    }

    private <T> void assertDataNotNull(T data) throws Exception {
        if(data == null) {
            throw new BadRequestException();
        }
    }

    private void assertValidGameID(int gameID) throws Exception {
        if(gameID == 0) {
            throw new BadRequestException();
        }
    }

    private void assertValidAuth(String authToken) throws Exception {
        if(authStorage.getAuth(authToken) == null) {
            throw new UnauthorizedException();
        }
    }

    private void assertUserExists(String username) throws Exception {
        if(userStorage.getUser(username) == null) {
            throw new UnauthorizedException();
        }
    }

    private void assertCorrectPassword(String inputPassword, String storedPassword) {
        if(!BCrypt.checkpw(inputPassword, storedPassword)) {
            throw new UnauthorizedException();
        }
    }

}
