package ir.nytrix.id.model;

/**
 * Stored state of one achievement for one player.
 *
 * @param progress    last stored progress value
 * @param completedAt completion time in epoch milliseconds, 0 when not completed
 */
public record AchievementProgress(long progress, long completedAt) {

    public boolean completed() {
        return completedAt > 0;
    }
}
