package server;

import chess.ChessGame;
import com.google.gson.Gson;
import dataaccess.*;
import dataaccess.sql.SQLAuthDAO;
import dataaccess.sql.SQLGameDAO;
import dataaccess.sql.SQLUserDAO;
import io.javalin.websocket.*;
import service.WebSocketService;
import websocket.commands.UserGameCommand;
import websocket.messages.LoadGameMessage;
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
        gson = new Gson();
        activeGames = new HashMap<>();
    }

    @Override
    public void handleConnect(WsConnectContext ctx) {
        ctx.enableAutomaticPings();
        System.out.println("WebSocket connected");
    }

    @Override
    public void handleMessage(WsMessageContext ctx) {
        ctx.send("WebSocket response: " + ctx.message());
        UserGameCommand userGameCommand = gson.fromJson(ctx.message(), UserGameCommand.class);
        switch (userGameCommand.getCommandType()) {
            case CONNECT -> connect(userGameCommand, ctx);
            case LEAVE -> leave(userGameCommand, ctx);
        }
    }

    private void connect(UserGameCommand userGameCommand, WsMessageContext ctx) {
        String authToken = userGameCommand.getAuthToken();
        Integer gameID = userGameCommand.getGameID();
        try {
            ChessGame.TeamColor playerColor = service.getPlayerColor(gameID, authToken);
            ChessGame game = service.getGame(gameID);
            LoadGameMessage serverMessage = new LoadGameMessage(game, playerColor);
            ctx.send(gson.toJson(serverMessage));
            if(activeGames.containsKey(gameID) && !activeGames.get(gameID).contains(ctx)) {
                //TODO: send notification message to all other clients
            }
            else {
                activeGames.computeIfAbsent(gameID, k -> new ArrayList<>()).add(ctx);
            }
        } catch (Exception ex) {
            // TODO: send error message
        }
    }

    private void leave(UserGameCommand userGameCommand, WsMessageContext ctx) {
        String authToken = userGameCommand.getAuthToken();
        Integer gameID = userGameCommand.getGameID();
        try {
            if (activeGames.containsKey(gameID)) {
                activeGames.get(gameID).remove(ctx);
            }
            service.removePlayerFromGame(gameID, authToken);
            // TODO: send notification message to all other clients
        } catch (Exception ex) {
            //TODO: send error message
        }
    }

    @Override
    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
    }
}
