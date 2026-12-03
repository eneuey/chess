package client;

import chess.ChessGame;
import chess.ChessMove;
import client.exception.ResponseException;
import model.GameDataResponse;
import websocket.messages.ServerMessage;

import java.util.ArrayList;
import java.util.HashMap;

public class ServerFacade {
    private final HttpCommunicator httpCommunicator;
    private final WebSocketCommunicator webSocketCommunicator;
    private String authToken;
    private HashMap<Integer, Integer> currentGames;

    public ServerFacade(String serverUrl, ServerMessageObserver messageObserver) {
        httpCommunicator = new HttpCommunicator(serverUrl);
        webSocketCommunicator = new WebSocketCommunicator(serverUrl, messageObserver);
        currentGames = new HashMap<>();
        authToken = "";
    }

    public void register(String username, String password, String email) {
        authToken = httpCommunicator.register(username, password, email);
    }

    public void login(String username, String password) {
        authToken = httpCommunicator.login(username, password);
    }

    public void logout() {
        httpCommunicator.logout();
        authToken = "";
    }

    public void createGame(String gameName) {
        httpCommunicator.createGame(gameName);
    }

    public String listGames() {
        ArrayList<GameDataResponse> games = httpCommunicator.listGames();
        if(!games.isEmpty()) {
            return createGameList(games);
        }
        return "No current games";
    }

    public void playGame(Integer gameListOrder, String playerColor) {
        assertValidGameListOrder(gameListOrder);
        Integer gameID = currentGames.get(gameListOrder);
        httpCommunicator.joinGame(gameID, playerColor);
        webSocketCommunicator.connect(gameID, authToken);
    }

//    public void observeGame(Integer gameListOrder) {
//        if(!currentGames.containsKey(gameListOrder)) {
//            throw new ResponseException(ResponseException.Code.ClientError,
//                    String.format("No game number %d exists", gameListOrder));
//        }
//        Integer gameID = currentGames.get(gameListOrder);
//        webSocketCommunicator.connect(gameID, authToken);
//    }

    public void requestBoard(Integer gameListOrder) {
        assertValidGameListOrder(gameListOrder);
        Integer gameID = currentGames.get(gameListOrder);
        webSocketCommunicator.connect(gameID, authToken);
    }

    public void leaveGame(Integer gameListOrder) {
        assertValidGameListOrder(gameListOrder);
        Integer gameID = currentGames.get(gameListOrder);
        webSocketCommunicator.leave(gameID, authToken);
    }

    public void makeMove(Integer gameListOrder, ChessMove move) {
        assertValidGameListOrder(gameListOrder);
        Integer gameID = currentGames.get(gameListOrder);
        webSocketCommunicator.makeMove(gameID, authToken, move);
    }

    private String createGameList(ArrayList<GameDataResponse> games) {
        StringBuilder gameList = new StringBuilder();
        for(int i = 0; i < games.size(); i++) {
            GameDataResponse currentGame = games.get(i);
            int gameListOrder = i + 1;
            int gameID = currentGame.gameID();
            String whiteUsername = (currentGame.whiteUsername() != null) ? currentGame.whiteUsername() : "Not assigned";
            String blackUsername = (currentGame.blackUsername() != null) ? currentGame.blackUsername() : "Not assigned";
            String gameName = currentGame.gameName();
            gameList.append(String.format("%d) %s%n" +
                            "   White Player: %s%n" +
                            "   Black Player: %s",
                    gameListOrder, gameName, whiteUsername, blackUsername));
            gameList.append(gameListOrder < games.size() ? "\n" : "");
            currentGames.put(gameListOrder, gameID);
        }
        return gameList.toString();
    }

    private void assertValidGameListOrder(Integer gameListOrder) {
        if(!currentGames.containsKey(gameListOrder)) {
            throw new ResponseException(ResponseException.Code.ClientError,
                    String.format("No game number %d exists", gameListOrder));
        }
    }
}
