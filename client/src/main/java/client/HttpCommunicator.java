package client;

import client.exception.ResponseException;
import com.google.gson.Gson;
import model.GameDataResponse;
import result.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Map;

public class HttpCommunicator {
    private final String serverURL;
    private final HttpClient client;
    private final Gson gson;
    private String authToken;

    public HttpCommunicator(String serverURL) {
        this.serverURL = serverURL;
        client = HttpClient.newHttpClient();
        gson = new Gson();
        authToken = "";
    }

    public String register(String username, String password, String email) throws ResponseException {
        String jsonRequestBody = gson.toJson(Map.of(
                "username", username,
                "password", password,
                "email", email));
        String jsonResponseBody = makePostRequest(jsonRequestBody, "user");
        authToken = gson.fromJson(jsonResponseBody, AuthenticationResult.class).getAuthToken();
        return authToken;
    }

    public String login(String username, String password) throws ResponseException {
        String jsonRequestBody = gson.toJson(Map.of(
                "username", username,
                "password", password));
        String jsonResponseBody = makePostRequest(jsonRequestBody, "session");
        authToken = gson.fromJson(jsonResponseBody, AuthenticationResult.class).getAuthToken();
        return authToken;
    }

    public void logout() throws ResponseException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(serverURL + "/session"))
                .header("Authorization", authToken)
                .DELETE()
                .build();
        sendHTTPRequest(request);
        authToken = "";
    }

    public void createGame(String gameName) throws ResponseException {
        String jsonRequestBody = gson.toJson(Map.of("gameName", gameName));
        makePostRequest(jsonRequestBody, "game");
    }

    public ArrayList<GameDataResponse> listGames() {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(serverURL + "/game"))
                .header("Authorization", authToken)
                .GET()
                .build();
        HttpResponse<String> response = sendHTTPRequest(request);
        return (ArrayList<GameDataResponse>)gson.fromJson(response.body(), ListGamesResult.class).getGames();
    }

    public void joinGame(Integer gameID, String playerColor) throws ResponseException {
        String jsonRequestBody = gson.toJson(Map.of(
                "playerColor", playerColor,
                "gameID", gameID));
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(serverURL + "/game"))
                .header("Content-Type", "application/json")
                .header("Authorization", authToken)
                .PUT(HttpRequest.BodyPublishers.ofString(jsonRequestBody))
                .build();
        sendHTTPRequest(request);
    }

    private String makePostRequest(String jsonBody, String path) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(serverURL + "/" + path))
                .header("Content-Type", "application/json")
                .header("Authorization", authToken)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        HttpResponse<String> response = sendHTTPRequest(request);
        return response.body();
    }

    private HttpResponse<String> sendHTTPRequest(HttpRequest request) throws ResponseException {
        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Throwable ex) {
            throw new ResponseException(ResponseException.Code.ServerError, "Error: Could not connect to server");
        }
        errorHandler(response);
        return response;
    }

    private void errorHandler(HttpResponse<String> response) throws ResponseException {
        int statusCode = response.statusCode();
        String jsonBody = response.body();
        if(statusCode != 200) {
            throw new ResponseException(ResponseException.Code.ServerError, deserializeErrorMessage(jsonBody));
        }
    }

    private String deserializeErrorMessage(String jsonBody) {
        Result result = gson.fromJson(jsonBody, Result.class);
        return result.getMessage();
    }
}
