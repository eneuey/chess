package client;

import com.google.gson.*;
import websocket.messages.LoadGameMessage;
import websocket.messages.ServerMessage;

import java.lang.reflect.Type;

public class ServerMessageDeserializer implements JsonDeserializer<ServerMessage> {

    @Override
    public ServerMessage deserialize(JsonElement json, Type typeOFT, JsonDeserializationContext context) throws JsonParseException {
        JsonObject object = json.getAsJsonObject();
        ServerMessage.ServerMessageType type =
                context.deserialize(object.get("serverMessageType"), ServerMessage.ServerMessageType.class);
        return switch (type) {
            case LOAD_GAME -> context.deserialize(json, LoadGameMessage.class);
            case ERROR -> context.deserialize(json, ServerMessage.class);
            case NOTIFICATION -> context.deserialize(json, ServerMessage.class);
        };
    }
}
