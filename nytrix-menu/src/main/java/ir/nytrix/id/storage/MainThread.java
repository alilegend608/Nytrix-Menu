package ir.nytrix.id.storage;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.logging.Level;

/** Bridges asynchronous storage results back to the Bukkit main thread. */
public final class MainThread {

    private final Plugin plugin;

    public MainThread(Plugin plugin) {
        this.plugin = plugin;
    }

    public Executor executor() {
        return task -> {
            if (!plugin.isEnabled()) {
                return; // The server is shutting down; there is nothing left to update.
            }
            if (Bukkit.isPrimaryThread()) {
                task.run();
            } else {
                Bukkit.getScheduler().runTask(plugin, task);
            }
        };
    }

    /** Runs {@code ok} or {@code fail} on the main thread once the future completes. */
    public <T> void await(CompletableFuture<T> future, Consumer<T> ok, Consumer<Throwable> fail) {
        future.whenCompleteAsync((value, error) -> {
            try {
                if (error != null) {
                    fail.accept(unwrap(error));
                } else {
                    ok.accept(value);
                }
            } catch (Throwable ex) {
                plugin.getLogger().log(Level.SEVERE, "Unhandled error in a storage callback", ex);
            }
        }, executor());
    }

    private static Throwable unwrap(Throwable throwable) {
        Throwable current = throwable;
        while ((current instanceof CompletionException || current instanceof ExecutionException) && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }
}
