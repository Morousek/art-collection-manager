package cz.artcollectionmanager.common.storage;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

public final class StorageCleanupScheduler {

    private StorageCleanupScheduler() {
    }

    public static void afterCommit(Runnable cleanup) {
        // No active transaction (e.g. tests without @Transactional) — run immediately.
        // Otherwise defer until after commit so files are not deleted on rollback.
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            cleanup.run();
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                cleanup.run();
            }
        });
    }
}
