package iwish.server.features.chat.domain;

public class SecretChatAccessPolicy {
    public boolean canAccess(int callerId, int wishOwnerId, boolean isFriendOfOwner) {
        return callerId != wishOwnerId && isFriendOfOwner;
    }
}