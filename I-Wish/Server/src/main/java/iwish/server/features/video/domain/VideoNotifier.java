package iwish.server.features.video.domain;

@FunctionalInterface
public interface VideoNotifier {
    void notifyGiftReceived(int recipientId, int completionId, String itemName);
}
