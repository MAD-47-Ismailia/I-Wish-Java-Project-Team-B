package iwish.server.features.contribution.domain;

@FunctionalInterface
public interface AfterCommit {
    void afterCommit(Runnable action);
}
