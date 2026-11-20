package service;

import chess.ChessGame;
import dataaccess.*;
import dataaccess.sql.SQLAuthDAO;
import dataaccess.sql.SQLGameDAO;
import dataaccess.sql.SQLUserDAO;
import exception.AlreadyTakenException;
import exception.BadRequestException;
import exception.DataAccessException;
import exception.UnauthorizedException;
import model.*;
import org.mindrot.jbcrypt.BCrypt;
import result.*;
import server.request.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.UUID;

public class Service {
    private final UserDAO userStorage;
    private final GameDAO gameStorage;
    private final AuthDAO authStorage;
    private int gameIDCounter = 0;

    public Service() {
        userStorage = new SQLUserDAO();
        gameStorage = new SQLGameDAO();
        authStorage = new SQLAuthDAO();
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
        UserData userData = new UserData(username, hashedPassword ,request.email());
        userStorage.createUser(userData);
        String authToken = generateAuthToken();
        AuthData authData = new AuthData(authToken, request.username());
        authStorage.createAuth(authData);
        return new AuthenticationResult(username, authToken);
    }

    public Result login(LoginRequest request) throws Exception {
        String username = request.username();
        assertNotNull(username, request.password());
        UserData userdata = userStorage.getUser(username);
        assertDataExists(userdata);
        assertCorrectPassword(request.password(), userdata.password());
        String authToken = generateAuthToken();
        AuthData authData = new AuthData(authToken, username);
        authStorage.createAuth(authData);
        return new AuthenticationResult(username, authToken);
    }

    public Response logout(String authToken) {
        try {
            if(authStorage.getAuth(authToken) == null) {
                return new Response(401, new Result("Error: unauthorized"));
            }
            authStorage.deleteAuth(authToken);
            return new Response(200, new Result(null));
        } catch(DataAccessException e) {
            return new Response(500, new Result(e.getMessage()));
        }
    }

    public Response listGames(String authToken) {
        try {
            if(authStorage.getAuth(authToken) == null) {
                return new Response(401, new Result("Error: unauthorized"));
            }
            Collection<GameDataResponse> gameList = convertGameDataToGameDataResponse(gameStorage.listGames());
            return new Response(200, new ResultListGames(null, gameList));
        } catch(DataAccessException e) {
            return new Response(500, new Result(e.getMessage()));
        }
    }

    public Response createGame(CreateGameRequest request, String authToken) {
        try {
            String gameName = request.gameName();
            if(gameName == null) {
                return new Response(400, new Result("Error: bad request"));
            }
            if(authStorage.getAuth(authToken) == null) {
                return new Response(401, new Result("Error: unauthorized"));
            }
            GameData gameData = new GameData(generateGameID(),null, null, gameName, new ChessGame());
            gameStorage.createGame(gameData);
            return new Response(200, new CreateGameResult(null, gameIDCounter));
        } catch(DataAccessException e) {
            return new Response(500, new Result(e.getMessage()));
        }
    }

    public Response joinGame(JoinGameRequest request, String authToken) {
        try {
            ChessGame.TeamColor playerColor = request.playerColor();
            int gameID = request.gameID();
            GameData gameData = gameStorage.getGame(gameID);
            if(gameID == 0 || playerColor == null || authToken == null || gameData == null) {
                return new Response(400, new Result("Error: bad request"));
            }
            AuthData authData = authStorage.getAuth(authToken);
            if(authData == null) {
                return new Response(401, new Result("Error: unauthorized"));
            }
            String username = authData.username();
            if(playerColor == ChessGame.TeamColor.WHITE) {
                if(gameData.whiteUsername() != null) {
                    return new Response(403, new Result("Error: already taken"));
                }
                else {
                    GameData updatedGameData = new GameData(gameData.gameID(), username,
                            gameData.blackUsername(), gameData.gameName(), gameData.game());
                    gameStorage.updateGame(gameData.gameID(), updatedGameData);
                    return new Response(200, new Result(null));
                }
            }
            else {
                if(gameData.blackUsername() != null) {
                    return new Response(403, new Result("Error: already taken"));
                }
                else {
                    GameData updatedGameData = new GameData(gameData.gameID(), gameData.whiteUsername(),
                            username, gameData.gameName(), gameData.game());
                    gameStorage.updateGame(gameData.gameID(), updatedGameData);
                    return new Response(200, new Result(null));
                }
            }
        } catch(DataAccessException e) {
            return new Response(500, new Result(e.getMessage()));
        }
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
                throw new BadRequestException("bad request");
            }
        }
    }

    private void assertUsernameAvailable(String username) throws Exception {
        if(userStorage.getUser(username) != null) {
            throw new AlreadyTakenException("already taken");
        }
    }

    private <T> void assertDataExists(T data) {
        if(data == null) {
            throw new UnauthorizedException("unauthorized");
        }
    }

    private void assertCorrectPassword(String inputPassword, String storedPassword) {
        if(!BCrypt.checkpw(inputPassword, storedPassword)) {
            throw new UnauthorizedException("unauthorized");
        }
    }

}
