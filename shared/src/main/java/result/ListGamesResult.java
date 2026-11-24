package result;

import model.GameDataResponse;

import java.util.Collection;

public class ListGamesResult extends Result {
    Collection<GameDataResponse> games;
    public ListGamesResult(Collection<GameDataResponse> games) {
        super(null);
        this.games = games;
    }
    public Collection<GameDataResponse> getGames() {
        return games;
    }
}
