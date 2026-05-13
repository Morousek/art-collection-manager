package cz.artcollectionmanager.common.storage;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class StorageCleanupSchedulerTest {

    @AfterEach
    void clearSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Nested
    class AfterCommit {

        @Test
        void runsCleanupImmediately_whenNoTransactionSynchronizationIsActive() {
            AtomicBoolean cleanupRan = new AtomicBoolean(false);

            StorageCleanupScheduler.afterCommit(() -> cleanupRan.set(true));

            assertThat(cleanupRan).isTrue();
        }

        @Test
        void defersCleanupUntilAfterCommit_whenTransactionSynchronizationIsActive() {
            AtomicBoolean cleanupRan = new AtomicBoolean(false);
            TransactionSynchronizationManager.initSynchronization();

            StorageCleanupScheduler.afterCommit(() -> cleanupRan.set(true));

            assertThat(cleanupRan).isFalse();

            TransactionSynchronization synchronization = TransactionSynchronizationManager.getSynchronizations().getFirst();
            synchronization.afterCommit();

            assertThat(cleanupRan).isTrue();
        }
    }
}
