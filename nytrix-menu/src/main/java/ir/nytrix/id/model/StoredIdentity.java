package ir.nytrix.id.model;

import java.util.UUID;

/** A player known to the database. */
public record StoredIdentity(UUID uuid, String name) {
}
