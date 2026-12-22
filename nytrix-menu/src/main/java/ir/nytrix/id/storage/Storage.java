package ir.nytrix.id.storage;

import ir.nytrix.id.model.FriendResult;
import ir.nytrix.id.model.PlayerProfile;
import ir.nytrix.id.model.SocialData;
import ir.nytrix.id.model.StoredIdentity;

import java.util.Optional;
import java.util.UUID;

/**
 * Storage abstraction. Implementations are blocking and must never touch the Bukkit API,
 * because they are always called from a storage thread (see {@link StorageExecutor}).
 * Friend operations are atomic: the decision and the change happen in one transaction.
 */
public interface Storage {

    void init() throws StorageException;

    void close();

    /** Loads a full profile, or empty when the player is unknown. */
    Optional<PlayerProfile> loadProfile(UUID uuid) throws StorageException;

    /** Persists identity, customization, settings, statistics, achievements and showcase. */
    void saveProfile(PlayerProfile profile) throws StorageException;

    /** Case-insensitive lookup of the most recently seen player with that name. */
    Optional<StoredIdentity> findByName(String name) throws StorageException;

    SocialData loadSocial(UUID uuid) throws StorageException;

    /** Sends a request, or accepts automatically when the target already requested the sender. */
    FriendResult sendRequest(UUID from, UUID to, int maxFriends) throws StorageException;

    FriendResult acceptRequest(UUID receiver, UUID sender, int maxFriends) throws StorageException;

    /** Deletes the request sender -> receiver (used for reject and cancel). */
    FriendResult removeRequest(UUID sender, UUID receiver) throws StorageException;

    FriendResult removeFriend(UUID a, UUID b) throws StorageException;
}
