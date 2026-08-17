package net.serveros.core.storage;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Common asynchronous CRUD interface for all storage engines.
 */
public interface StorageProvider {

    /**
     * Initializes storage tables or folders.
     *
     * @return CompletableFuture completing on successful initialization
     */
    CompletableFuture<Void> init();

    /**
     * Closes connections or flushes buffers cleanly.
     *
     * @return CompletableFuture completing on clean shutdown
     */
    CompletableFuture<Void> close();

    /**
     * Loads a key-value data map asynchronously.
     *
     * @param category Data category (e.g. "homes", "warps", "players")
     * @param key      Unique entry key (e.g. player UUID, warp name)
     * @return Future containing Optional Map of loaded data
     */
    CompletableFuture<Optional<Map<String, Object>>> loadData(String category, String key);

    /**
     * Saves a key-value data map asynchronously.
     *
     * @param category Data category
     * @param key      Unique entry key
     * @param data     Data map to persist
     * @return Future completing when write is confirmed
     */
    CompletableFuture<Void> saveData(String category, String key, Map<String, Object> data);

    /**
     * Deletes an entry asynchronously.
     *
     * @param category Data category
     * @param key      Unique entry key
     * @return Future returning true if an entry was deleted
     */
    CompletableFuture<Boolean> deleteData(String category, String key);

    /**
     * Lists all keys in a given category.
     *
     * @param category Data category
     * @return Future containing list of keys
     */
    CompletableFuture<List<String>> listKeys(String category);

    /**
     * Checks if an entry exists.
     *
     * @param category Data category
     * @param key      Unique entry key
     * @return Future returning true if key exists
     */
    CompletableFuture<Boolean> hasData(String category, String key);

    /**
     * Gets the storage backend type.
     *
     * @return StorageType
     */
    StorageType getType();
}
