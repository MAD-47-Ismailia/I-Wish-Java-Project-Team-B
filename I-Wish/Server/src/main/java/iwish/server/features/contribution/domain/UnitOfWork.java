package iwish.server.features.contribution.domain;

import java.util.function.Supplier;

@FunctionalInterface
public interface UnitOfWork {
    <T> T inTransaction(Supplier<T> work);
}
