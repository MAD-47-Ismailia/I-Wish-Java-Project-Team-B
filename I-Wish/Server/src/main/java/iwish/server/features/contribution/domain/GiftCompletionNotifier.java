package iwish.server.features.contribution.domain;

@FunctionalInterface
public interface GiftCompletionNotifier {
    void giftCompleted(int recipientId, int completionId, String itemName);
}
