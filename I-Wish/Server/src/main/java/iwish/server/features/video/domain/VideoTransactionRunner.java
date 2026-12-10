package iwish.server.features.video.domain;

import java.util.function.Supplier;

public interface VideoTransactionRunner {
    <T> T inTransaction(Supplier<T> work);
}
