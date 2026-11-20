package result;

public class AuthenticationResult extends Result {
    private final String username;
    private final String authToken;
    public AuthenticationResult(String username, String authToken) {
        super(null);
        this.username = username;
        this.authToken = authToken;
    }
    public String getUsername() {
        return username;
    }
    public String getAuthToken() {
        return authToken;
    }
}
