package iwish.server.features.friends.domain;

public class FriendsException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final FriendsError error;

    public FriendsException(FriendsError error) {
        super(error.message());
        this.error = error;
    }

    public FriendsError error() {
        return error;
    }
}
