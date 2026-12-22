package ir.nytrix.id.service;

/** Group and prefix of a player as reported by a permission plugin. */
public record RankInfo(String group, String prefix) {

    public static final RankInfo EMPTY = new RankInfo("", "");
}
