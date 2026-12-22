package ir.nytrix.id.service;

import java.util.Locale;

/** Result of a validated customization or settings action. */
public enum ActionResult {
    OK("customize.saved"),
    INVALID("customize.invalid"),
    NO_PERMISSION("no-permission"),
    LOCKED("customize.locked"),
    LIMIT("customize.limit"),
    DISABLED("feature-disabled");

    private final String messageKey;

    ActionResult(String messageKey) {
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }

    /** Stable machine-readable code used by the Fabric bridge. */
    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }
}
