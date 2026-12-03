package server;

import chess.ChessGame;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dataaccess.*;
import dataaccess.sql.SQLAuthDAO;
import dataaccess.sql.SQLGameDAO;
import dataaccess.sql.SQLUserDAO;
import io.javalin.websocket.*;
import service.WebSocketService;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;


public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {
    private final WebSocketService service;
    private final Gson gson;
    private HashMap<Integer, List<WsMessageContext>> activeGames;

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
        }
    }

    private void connect(UserGameCommand userGameCommand, WsMessageContext ctx) {
        String authToken = userGameCommand.getAuthToken();
        Integer gameID = userGameCommand.getGameID();
        try {
            ChessGame.TeamColor playerColor = service.getPlayerColor(gameID, authToken);
            ChessGame game = service.getGame(gameID);
            LoadGameMessage loadGameMessage = new LoadGameMessage(game, playerColor);
            ctx.send(gson.toJson(loadGameMessage));
            if(!activeGames.containsKey(gameID)) {
                List<WsMessageContext> gameUsers = new ArrayList<>();
                gameUsers.add(ctx);
                activeGames.put(gameID, gameUsers);
            }
            else if(!activeGames.get(gameID).contains(ctx)) {
                String username = service.getUsername(authToken);
                sendNotificationMessage(String.format("%s has joined the game.", username), gameID);
                activeGames.get(gameID).add(ctx);
            }
        } catch (Exception ex) {
            sendErrorMessage("Internal error: Could not get game", ctx);
        }
    }

    private void leave(UserGameCommand userGameCommand, WsMessageContext ctx) {
        String authToken = userGameCommand.getAuthToken();
        Integer gameID = userGameCommand.getGameID();
        try {
            activeGames.get(gameID).remove(ctx);
            service.removePlayerFromGame(gameID, authToken);
            if(activeGames.get(gameID).isEmpty()) {
                activeGames.remove(gameID);
            }
            else {
                String username = service.getUsername(authToken);
                sendNotificationMessage(String.format("%s has left the game.", username), gameID);
            }
        } catch (Exception ex) {
            sendErrorMessage("Internal error: failed to leave", ctx);
        }
    }

    private void makeMove(MakeMoveCommand makeMoveCommand, WsMessageContext ctx) {
        NotificationMessage msg = new NotificationMessage(makeMoveCommand.getMove().toString());
        ctx.send(gson.toJson(msg));
    }

    private void sendErrorMessage(String message, WsMessageContext ctx) {
        ErrorMessage errorMessage = new ErrorMessage(message);
        ctx.send(gson.toJson(errorMessage));
    }

    private void sendNotificationMessage(String message, Integer gameID) {
        List<WsMessageContext> users = activeGames.get(gameID);
        NotificationMessage notificationMessage = new NotificationMessage(message);
        for(WsMessageContext ctx : users) {
            ctx.send(gson.toJson(notificationMessage));
        }
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
    }
}
