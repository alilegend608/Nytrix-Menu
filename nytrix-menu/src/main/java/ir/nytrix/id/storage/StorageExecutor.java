package ir.nytrix.id.storage;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Single dedicated thread for all database work. A single thread keeps writes ordered, so the last save
 * of a profile always wins and friend operations never interleave.
 */
public final class StorageExecutor {

    @FunctionalInterface
    public interface Task<T> {
        T run() throws Exception;
    }

    private final Logger logger;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "NytrixID-Storage");
        thread.setDaemon(true);
        return thread;
    });

    public StorageExecutor(Logger logger) {
        this.logger = logger;
    }

    public <T> CompletableFuture<T> submit(Task<T> task) {
        try {
            return CompletableFuture.supplyAsync(() -> {
                try {
                    return task.run();
                } catch (Exception ex) {
                    throw new CompletionException(ex);
                }
            }, executor);
        } catch (RejectedExecutionException ex) {
            return CompletableFuture.failedFuture(ex);
        }
    }

    /** Stops accepting work and waits for queued tasks (used during shutdown). */
    public void shutdownAndWait(int seconds) {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(seconds, TimeUnit.SECONDS)) {
                logger.warning("Storage thread did not finish in " + seconds + "s, forcing shutdown.");
                executor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
