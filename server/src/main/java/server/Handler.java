package server;

import com.google.gson.Gson;
import exception.AlreadyTakenException;
import exception.BadRequestException;
import exception.UnauthorizedException;
import io.javalin.http.Context;
import result.Response;
import result.Result;
import server.request.*;
import service.*;

public class Handler {
    private final Service service;
    private final Result EMPTY_RESULT = new Result(null);

    public Handler() {
        service = new Service();
    }

    public void clear(Context ctx) {
        try {
            service.clear();
            sendSuccessResponse(EMPTY_RESULT, ctx);
        } catch(Exception ex) {
            errorHandler(ex, ctx);
        }
    }

    public void register(Context ctx) {
        try {
            RegisterRequest request = deserializeJsonBody(ctx.body(), RegisterRequest.class);
            sendSuccessResponse(service.register(request), ctx);
        }
        catch(Exception ex) {
            errorHandler(ex, ctx);
        }
    }

    public void login(Context ctx) {
        try {
            LoginRequest request = deserializeJsonBody(ctx.body(), LoginRequest.class);
            sendSuccessResponse(service.login(request), ctx);
        } catch(Exception ex) {
            errorHandler(ex, ctx);
        }
    }

    public void logout(Context ctx) {
        ctx.contentType("application/json");
        Gson gson = new Gson();
        String authToken = ctx.header("Authorization");
        sendResponse(service.logout(authToken), ctx);
    }

    public void listGames(Context ctx) {
        ctx.contentType("application/json");
        Gson gson = new Gson();
        String authToken = ctx.header("Authorization");
        sendResponse(service.listGames(authToken), ctx);
    }

    public void createGame(Context ctx) {
        ctx.contentType("application/json");
        Gson gson = new Gson();
        String authToken = ctx.header("Authorization");
        CreateGameRequest request = gson.fromJson(ctx.body(), CreateGameRequest.class);
        sendResponse(service.createGame(request, authToken), ctx);
    }

    public void joinGame(Context ctx) {
        ctx.contentType("application/json");
        Gson gson = new Gson();
        String authToken = ctx.header("Authorization");
        JoinGameRequest request = gson.fromJson(ctx.body(), JoinGameRequest.class);
        sendResponse(service.joinGame(request, authToken), ctx);
    }

    private void sendResponse(Response response, Context ctx) {
        ctx.status(response.status());
        ctx.result(serializeJsonBody(response.result()));
    }

    private void sendSuccessResponse(Result result, Context ctx) {
        ctx.contentType("application/json");
        ctx.status(200);
        ctx.result(serializeJsonBody(result));
    }

    private void errorHandler(Exception ex, Context ctx) {
        switch (ex) {
            case BadRequestException badRequestException -> ctx.status(400);
            case UnauthorizedException unauthorizedException -> ctx.status(401);
            case AlreadyTakenException alreadyTakenException -> ctx.status(403);
            default -> ctx.status(500);
        }
        Result result = new Result("Error: " + ex.getMessage());
        ctx.result(serializeJsonBody(result));
    }

    private String serializeJsonBody(Result input) {
        Gson gson = new Gson();
        return gson.toJson(input);
    }

    private <T> T deserializeJsonBody(String jsonBody, Class<T> responseType) {
        Gson gson = new Gson();
        return gson.fromJson(jsonBody, responseType);
    }

}
