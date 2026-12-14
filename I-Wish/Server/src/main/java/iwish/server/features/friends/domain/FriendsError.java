package iwish.server.features.friends.domain;

public enum FriendsError {
    SELF_REQUEST("You cannot send a friend request to yourself."),
    USER_NOT_FOUND("That user does not exist."),
    ALREADY_FRIENDS("You are already friends."),
    REQUEST_ALREADY_PENDING("A friend request between you is already pending."),
    REQUEST_DECLINED("This person declined your request. They can still send you one."),
    REQUEST_NOT_FOUND("No pending friend request was found."),
    NOT_RECIPIENT("Only the recipient can answer this friend request."),
    NOT_FRIENDS("You are not friends.");

    private final String message;

    FriendsError(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
