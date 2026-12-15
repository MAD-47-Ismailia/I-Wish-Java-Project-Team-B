package iwish.client.core.network;

import iwish.common.protocol.Response;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;


public final class ResponseRouter {

    private final ConcurrentHashMap<String, CompletableFuture<Response>> pending = new ConcurrentHashMap<>();

    public CompletableFuture<Response> register(String requestId) {
        Objects.requireNonNull(requestId, "requestId");
        CompletableFuture<Response> future = new CompletableFuture<>();
        CompletableFuture<Response> previous = pending.put(requestId, future);
        if (previous != null) {
            previous.cancel(false);
        }
        return future;
    }

    public boolean complete(Response response) {
        if (response == null || response.getRequestId() == null) {
            return false;
        }
        CompletableFuture<Response> future = pending.remove(response.getRequestId());
        if (future == null) {
            return false;
        }
        future.complete(response);
        return true;
    }

    public void remove(String requestId) {
        if (requestId != null) {
            pending.remove(requestId);
        }
    }

    public void failAll(Throwable cause) {
        Throwable error = cause != null ? cause : new IllegalStateException("Connection closed");
        for (String key : pending.keySet()) {
            CompletableFuture<Response> future = pending.remove(key);
            if (future != null) {
                future.completeExceptionally(error);
            }
        }
    }

    public int pendingCount() {
        return pending.size();
    }
}
