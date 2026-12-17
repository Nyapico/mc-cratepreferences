package net.domcraft.domcratepreferences;
import java.util.UUID;
/** No optional API linkage is permitted here. */
public interface PreferenceReader {
    PreferenceReader ON = uuid -> true;
    boolean animationsEnabled(UUID playerId);
    default void detach() {}
}
