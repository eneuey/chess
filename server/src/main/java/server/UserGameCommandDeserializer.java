package server;

import com.google.gson.*;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;

import java.lang.reflect.Type;

public class UserGameCommandDeserializer implements JsonDeserializer<UserGameCommand>  {
    @Override
    public UserGameCommand deserialize(JsonElement json, Type typeOFT, JsonDeserializationContext context) throws JsonParseException {
        JsonObject object = json.getAsJsonObject();
        UserGameCommand.CommandType type =
                context.deserialize(object.get("commandType"), UserGameCommand.CommandType.class);
        return switch (type) {
            case MAKE_MOVE -> context.deserialize(json, MakeMoveCommand.class);
            case CONNECT, LEAVE, RESIGN -> new UserGameCommand(
                    type,
                    context.deserialize(object.get("authToken"), String.class),
                    context.deserialize(object.get("gameID"), Integer.class));
        };
    }
}
