package ir.nytrix.id.model;

import java.util.Locale;

/** Outcome of a friend operation, decided inside a database transaction. */
public enum FriendResult {
    SENT,
    ACCEPTED,
    REQUEST_REMOVED,
    FRIEND_REMOVED,
    SELF,
    UNKNOWN_PLAYER,
    ALREADY_FRIENDS,
    DUPLICATE,
    DISABLED,
    LIMIT_SELF,
    LIMIT_TARGET,
    NO_REQUEST,
    NOT_FRIENDS;

    /** Message key suffix, e.g. LIMIT_SELF becomes "limit-self". */
    public String key() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
