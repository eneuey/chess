package server;

import com.google.gson.Gson;
import exception.AlreadyTakenException;
import exception.BadRequestException;
import exception.UnauthorizedException;
import io.javalin.http.Context;
import result.Result;
import server.request.*;
import service.*;

public class HttpHandler {
    private final HttpService service;
    private final Gson gson;

    public HttpHandler() {
        service = new HttpService();
        gson = new Gson();
    }

    public void clear(Context ctx) {
        try {
            service.clear();
            sendSuccessResponse(ctx);
        } catch(Exception ex) {
            errorHandler(ex, ctx);
        }
    }

    public void register(Context ctx) {
        try {
            RegisterRequest request = gson.fromJson(ctx.body(), RegisterRequest.class);
            sendSuccessResponse(service.register(request), ctx);
        }
        catch(Exception ex) {
            errorHandler(ex, ctx);
        }
    }

    public void login(Context ctx) {
        try {
            LoginRequest request = gson.fromJson(ctx.body(), LoginRequest.class);
            sendSuccessResponse(service.login(request), ctx);
        } catch(Exception ex) {
            errorHandler(ex, ctx);
        }
    }

    public void logout(Context ctx) {
        try {
            service.logout(ctx.header("Authorization"));
            sendSuccessResponse(ctx);
        } catch(Exception ex) {
            errorHandler(ex, ctx);
        }

    }

    public void listGames(Context ctx) {
        try {
            String authToken = ctx.header("Authorization");
            sendSuccessResponse(service.listGames(authToken), ctx);
        } catch(Exception ex) {
            errorHandler(ex, ctx);
        }

    }

    public void createGame(Context ctx) {
        try {
            String authToken = ctx.header("Authorization");
            CreateGameRequest request = gson.fromJson(ctx.body(), CreateGameRequest.class);
            sendSuccessResponse(service.createGame(request, authToken), ctx);
        } catch(Exception ex) {
            errorHandler(ex, ctx);
        }
    }

    public void joinGame(Context ctx) {
        try {
            String authToken = ctx.header("Authorization");
            JoinGameRequest request = gson.fromJson(ctx.body(), JoinGameRequest.class);
            service.joinGame(request, authToken);
            sendSuccessResponse(ctx);
        } catch(Exception ex) {
            errorHandler(ex, ctx);
        }
    }

    private void sendSuccessResponse(Context ctx) {
        ctx.contentType("application/json");
        ctx.status(200);
        ctx.result(gson.toJson(new Result(null)));
    }

    private void sendSuccessResponse(Result result, Context ctx) {
        ctx.contentType("application/json");
        ctx.status(200);
        ctx.result(gson.toJson(result));
    }

    private void errorHandler(Exception ex, Context ctx) {
        switch (ex) {
            case BadRequestException badRequestException -> ctx.status(400);
            case UnauthorizedException unauthorizedException -> ctx.status(401);
            case AlreadyTakenException alreadyTakenException -> ctx.status(403);
            default -> ctx.status(500);
        }
        Result result = new Result("Error: " + ex.getMessage());
        ctx.result(gson.toJson(result));
    }

}
