package iwish.server.features.friends.domain;

@FunctionalInterface
public interface PresenceChecker {
    boolean isOnline(int userId);
}
