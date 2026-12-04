package client;

import chess.ChessMove;
import client.exception.ResponseException;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import jakarta.websocket.*;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.net.URI;

public class WebSocketCommunicator extends Endpoint {
    private final Session session;
    private final Gson gson =
            new GsonBuilder().registerTypeAdapter(ServerMessage.class, new ServerMessageDeserializer()).create();

    public WebSocketCommunicator(String url, ServerMessageObserver messageObserver) throws ResponseException {
        try {
            url = url.replace("http", "ws");
            URI webSocketURI = new URI(url + "/ws");
            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, webSocketURI);
            this.session.addMessageHandler(new MessageHandler.Whole<String>() {
                public void onMessage(String message) {
                    ServerMessage serverMessage = gson.fromJson(message, ServerMessage.class);
                    messageObserver.notify(serverMessage);
                }
            });
        } catch(Exception ex) {
            throw new ResponseException(ResponseException.Code.ServerError, ex.getMessage());
        }
    }

    public void connect(Integer gameID, String authToken) {
        UserGameCommand connectCommand = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID);
        send(gson.toJson(connectCommand));
    }

    public void makeMove(Integer gameID, String authToken, ChessMove move) {
        MakeMoveCommand makeMoveCommand = new MakeMoveCommand(gameID, authToken, move);
        send(gson.toJson(makeMoveCommand));
    }

    public void leave(Integer gameID, String authToken) {
        UserGameCommand leaveCommand = new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameID);
        send(gson.toJson(leaveCommand));
    }

    public void resign(Integer gameID, String authToken) {
        UserGameCommand resignCommand = new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameID);
        send(gson.toJson(resignCommand));
    }

    private void send(String msg) throws ResponseException {
        try {
            this.session.getBasicRemote().sendText(msg);
        } catch (Exception ex) {
            throw new ResponseException(ResponseException.Code.ServerError, ex.getMessage());
        }
    }

    public void onOpen(Session session, EndpointConfig endpointConfig) { }

}
