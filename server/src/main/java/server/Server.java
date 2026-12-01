package server;

import exception.DataAccessException;
import dataaccess.sql.DatabaseManager;
import io.javalin.*;

public class Server {

    private final Javalin javalin;
    private final HttpHandler httpHandler;

    public Server() {
        try {
            DatabaseManager.createDatabase();
            DatabaseManager.createTables();
        } catch (DataAccessException ex) {
            System.out.println(ex.getCause().toString());
        }
        httpHandler = new HttpHandler();
        javalin = Javalin.create(config -> config.staticFiles.add("web"));
        javalin.delete("/db", httpHandler::clear);
        javalin.post("/user", httpHandler::register);
        javalin.post("/session", httpHandler::login);
        javalin.delete("/session", httpHandler::logout);
        javalin.get("/game", httpHandler::listGames);
        javalin.post("/game", httpHandler::createGame);
        javalin.put("/game", httpHandler::joinGame);
        javalin.ws("/ws", ws -> {
            ws.onConnect(ctx -> {
                ctx.enableAutomaticPings();
                System.out.println("WebSocket connected");
            });
            ws.onMessage(ctx -> ctx.send("WebSocket response: " + ctx.message()));
            ws.onClose(ctx -> System.out.println("WebSocket closed"));
        });
    }

    public int run(int desiredPort) {
        javalin.start(desiredPort);
        return javalin.port();
    }

    public void stop() {
        javalin.stop();
    }
}
