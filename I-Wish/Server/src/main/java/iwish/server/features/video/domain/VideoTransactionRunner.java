package iwish.server.features.video.domain;

import java.util.function.Supplier;

public interface VideoTransactionRunner {
    VideoTransactionRunner DIRECT = new VideoTransactionRunner() {
        @Override
        public <T> T inTransaction(Supplier<T> work) {
            return work.get();
        }
    };

    <T> T inTransaction(Supplier<T> work);
}
