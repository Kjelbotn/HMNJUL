package no.bangerfabrikken.hmnsjulekalender;

/**
 * Pure text formatting for the investigation objective HUD.
 *
 * Kept separate from the Minecraft event/service class so its behaviour can
 * be verified by ordinary JVM unit tests without loading Minecraft classes.
 */
public final class ObjectiveText {
    private static final int MAX_OBJECTIVE_CHARS = 32;

    private ObjectiveText() {}

    public static String fit(String objective) {
        if (objective == null || objective.isBlank()) return "";
        String clean = objective.replaceAll("\\s+", " ").strip();
        if (clean.length() <= MAX_OBJECTIVE_CHARS) return clean;
        int cut = clean.lastIndexOf(' ', MAX_OBJECTIVE_CHARS - 1);
        if (cut < 24) cut = MAX_OBJECTIVE_CHARS - 1;
        return clean.substring(0, cut).stripTrailing() + "…";
    }
}
