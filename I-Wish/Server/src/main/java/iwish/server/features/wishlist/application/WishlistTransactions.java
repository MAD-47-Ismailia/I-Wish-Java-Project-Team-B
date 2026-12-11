package iwish.server.features.wishlist.application;

import iwish.server.core.db.TransactionRunner;
import java.util.function.Supplier;

final class WishlistTransactions {
    private WishlistTransactions() {
    }

    static <T> T run(TransactionRunner transactionRunner, Supplier<T> work) {
        return transactionRunner != null ? transactionRunner.inTransaction(work) : work.get();
    }

    static void runVoid(TransactionRunner transactionRunner, Runnable work) {
        run(transactionRunner, () -> {
            work.run();
            return null;
        });
    }
}
