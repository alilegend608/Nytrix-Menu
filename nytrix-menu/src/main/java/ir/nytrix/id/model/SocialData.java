package ir.nytrix.id.model;

import java.util.Map;
import java.util.UUID;

/** Friends and friend requests of one player (uuid to last known name). */
public record SocialData(Map<UUID, String> friends, Map<UUID, String> incoming, Map<UUID, String> outgoing) {
}
