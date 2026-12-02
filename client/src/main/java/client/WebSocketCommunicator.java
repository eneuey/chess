package client;

import client.exception.ResponseException;
import jakarta.websocket.*;

import java.net.URI;

public class WebSocketCommunicator extends Endpoint {
    Session session;

    public WebSocketCommunicator(String url, ServerMessageObserver messageObserver) throws ResponseException {
        try {
            url = url.replace("http", "ws");
            URI webSocketURI = new URI(url + "/ws");
            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, webSocketURI);
            this.session.addMessageHandler(new MessageHandler.Whole<String>() {
                public void onMessage(String message) {
                    System.out.print(message);
                }
            });
        } catch(Exception ex) {
            throw new ResponseException(ResponseException.Code.ServerError, ex.getMessage());
        }
    }

    public void send(String msg) throws ResponseException {
        try {
            this.session.getBasicRemote().sendText(msg);
        } catch (Exception ex) {
            throw new ResponseException(ResponseException.Code.ServerError, ex.getMessage());
        }
    }

    public void onOpen(Session session, EndpointConfig endpointConfig) { }

}
