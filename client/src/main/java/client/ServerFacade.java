package client;

public class ServerFacade {
    private final HttpCommunicator httpCommunicator;
    private final WebSocketCommunicator webSocketCommunicator;

    public ServerFacade(String serverUrl) {
        httpCommunicator = new HttpCommunicator(serverUrl);
        webSocketCommunicator = new WebSocketCommunicator(serverUrl);
    }

    public void register(String username, String password, String email) {
        httpCommunicator.register(username, password, email);
    }

    public void login(String username, String password) {
        httpCommunicator.login(username, password);
    }

    public void logout() {
        httpCommunicator.logout();
    }

    public void createGame(String gameName) {
        httpCommunicator.createGame(gameName);
    }

    public String listGames() {
        return httpCommunicator.listGames();
    }

    public void playGame(Integer gameListOrder, String playerColor) {
        httpCommunicator.playGame(gameListOrder, playerColor);
    }

    public void observeGame(Integer gameListOrder) {
        httpCommunicator.observeGame(gameListOrder);
    }

    public void testWebSockets(String message) {
        webSocketCommunicator.send(message);
    }
}
