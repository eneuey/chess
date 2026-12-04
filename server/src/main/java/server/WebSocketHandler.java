package server;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import exception.DataAccessException;
import io.javalin.websocket.*;
import model.GameData;
import service.WebSocketService;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;


public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {
    private final WebSocketService service;
    private final Gson gson;
    private HashMap<Integer, List<GameUser>> activeGames;

    public WebSocketHandler() {
        service = new WebSocketService();
        gson = new GsonBuilder().registerTypeAdapter(UserGameCommand.class, new UserGameCommandDeserializer()).create();
        activeGames = new HashMap<>();
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        ctx.enableAutomaticPings();
        System.out.println("WebSocket connected");
    }

    @Override
    public void handleMessage(WsMessageContext ctx) {
        UserGameCommand userGameCommand = gson.fromJson(ctx.message(), UserGameCommand.class);
        switch (userGameCommand.getCommandType()) {
            case CONNECT -> connect(userGameCommand, ctx);
            case LEAVE -> leave(userGameCommand, ctx);
            case MAKE_MOVE -> makeMove((MakeMoveCommand) userGameCommand, ctx);
            case RESIGN -> resign(userGameCommand, ctx);
        }
    }

    private void connect(UserGameCommand userGameCommand, WsMessageContext ctx) {
        String authToken = userGameCommand.getAuthToken();
        Integer gameID = userGameCommand.getGameID();
        try {
            ChessGame.TeamColor perspective = service.getPerspective(gameID, authToken);
            GameData gameData = service.getGameData(gameID);
            LoadGameMessage loadGameMessage = new LoadGameMessage(
                    gameData.game(), perspective, gameData.whiteUsername(), gameData.blackUsername());
            ctx.send(gson.toJson(loadGameMessage));
            String username = service.getUsername(authToken);
            GameUser gameUser = new GameUser(username, perspective, service.isPlayer(gameID, authToken), ctx);
            if(!activeGames.containsKey(gameID)) {
                List<GameUser> gameUsers = new ArrayList<>();
                gameUsers.add(gameUser);
                activeGames.put(gameID, gameUsers);
            }
            else if(!activeGames.get(gameID).contains(gameUser)) {
                String userPerspective = (perspective == ChessGame.TeamColor.WHITE)
                        ? "white"
                        : "black";
                String userRole = (gameUser.isPlayer())
                        ? userPerspective
                        : "an observer";
                notifyAll(String.format("%s has joined the game as %s.", username, userRole), gameID);
                activeGames.get(gameID).add(gameUser);
            }
        } catch (Exception ex) {
            sendErrorMessage("Internal error: Could not connect to game", ctx);
        }
    }

    private void leave(UserGameCommand userGameCommand, WsMessageContext ctx) {
        String authToken = userGameCommand.getAuthToken();
        Integer gameID = userGameCommand.getGameID();
        try {
            List<GameUser> gameUsers = activeGames.get(gameID);
            gameUsers.removeIf(user -> Objects.equals(user.ctx(), ctx));
            service.removePlayerFromGame(gameID, authToken);
            if(activeGames.get(gameID).isEmpty()) {
                activeGames.remove(gameID);
            }
            else {
                String username = service.getUsername(authToken);
                notifyOthers(String.format("%s has left the game.", username), gameID, ctx);
            }
        } catch (Exception ex) {
            sendErrorMessage("Internal error: failed to leave", ctx);
        }
    }

    private void makeMove(MakeMoveCommand makeMoveCommand, WsMessageContext ctx) {
        ChessMove move = makeMoveCommand.getMove();
        Integer gameID = makeMoveCommand.getGameID();
        String authToken = makeMoveCommand.getAuthToken();
        try {
            String username = service.getUsername(authToken);
            service.makeMove(gameID, authToken, move);
            GameData gameData = service.getGameData(gameID);
            ChessGame.TeamColor opponentColor = (service.getPerspective(gameID, authToken) == ChessGame.TeamColor.WHITE)
                    ? ChessGame.TeamColor.BLACK
                    : ChessGame.TeamColor.WHITE;
            String opponentUsername = (opponentColor == ChessGame.TeamColor.WHITE)
                    ? gameData.whiteUsername()
                    : gameData.blackUsername();
            ChessGame game = gameData.game();
            loadGameForAll(gameID, game);
            notifyOthers(String.format("%s moved %s", username, move), gameID, ctx);
            if(game.isInCheckmate(opponentColor)) {
                notifyAll(String.format("%s is in checkmate! Game is over and %s wins!", opponentUsername, username), gameID);
            }
            else if(game.isInCheck(opponentColor)) {
                notifyAll(String.format("%s is in check!", opponentUsername), gameID);
            }
            else if(game.isInStalemate(opponentColor)) {
                notifyAll(String.format("%s is in stalemate! Game ends in a tie!", opponentUsername), gameID);
            }
        } catch (InvalidMoveException ex) {
            sendErrorMessage(ex.getMessage(), ctx);
        } catch (Exception ex) {
            sendErrorMessage("Internal error: could not make move", ctx);
        }
    }

    private void resign(UserGameCommand userGameCommand, WsMessageContext ctx) {
        String authToken = userGameCommand.getAuthToken();
        Integer gameID = userGameCommand.getGameID();
        try {
            service.resign(gameID, authToken);
            String username = service.getUsername(authToken);
            String opponentUsername = getOpponentUsername(gameID, authToken);
            notifyAll(String.format("%s resigned! Game is over and %s wins!", username, opponentUsername), gameID);
        } catch (InvalidMoveException ex) {
            sendErrorMessage(ex.getMessage(), ctx);
        } catch (Exception ex) {
            sendErrorMessage("Internal error: resignation failed", ctx);
        }
    }

    private void sendErrorMessage(String message, WsMessageContext ctx) {
        ErrorMessage errorMessage = new ErrorMessage(message);
        ctx.send(gson.toJson(errorMessage));
    }

    private void loadGameForAll(Integer gameID, ChessGame game) throws DataAccessException {
        List<GameUser> users = activeGames.get(gameID);
        GameData gameData = service.getGameData(gameID);
        for(GameUser user : users) {
            LoadGameMessage loadGameMessage = new LoadGameMessage(
                    game, user.perspective(), gameData.whiteUsername(), gameData.blackUsername());
            WsMessageContext ctx = user.ctx();
            ctx.send(gson.toJson(loadGameMessage));
        }
    }

    private void notifyAll(String message, Integer gameID) {
        List<GameUser> users = activeGames.get(gameID);
        NotificationMessage notificationMessage = new NotificationMessage(message);
        for(GameUser user : users) {
            WsMessageContext ctx = user.ctx();
            ctx.send(gson.toJson(notificationMessage));
        }
    }

    private void notifyOthers(String message, Integer gameID, WsMessageContext ctx) {
        List<GameUser> users = activeGames.get(gameID);
        NotificationMessage notificationMessage = new NotificationMessage(message);
        for(GameUser user : users) {
            WsMessageContext currentCtx = user.ctx();
            if(!Objects.equals(currentCtx, ctx)) {
                currentCtx.send(gson.toJson(notificationMessage));
            }
        }
    }

    private String getOpponentUsername(Integer gameID, String authToken) throws DataAccessException {
        GameData gameData = service.getGameData(gameID);
        ChessGame.TeamColor opponentColor = (service.getPerspective(gameID, authToken) == ChessGame.TeamColor.WHITE)
                ? ChessGame.TeamColor.BLACK
                : ChessGame.TeamColor.WHITE;
        return (opponentColor == ChessGame.TeamColor.WHITE)
                ? gameData.whiteUsername()
                : gameData.blackUsername();
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
    }
}
