package net.domcraft.domcratepreferences;
import java.util.*;
import java.util.function.Supplier;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import su.nightexpress.excellentcrates.api.opening.Opening;
import su.nightexpress.excellentcrates.opening.OpeningManager;
/** Main-thread monitor. EC alone owns keys, selection, rewards, refund and lifecycle. */
public final class OpeningMonitor implements Runnable {
    private final OpeningManager manager;
    private final Supplier<PreferenceReader> preferences;
    private final Logger logger;
    private final IdentityHashMap<Opening, Decision> decisions = new IdentityHashMap<>();
    private static final class Decision {
        final boolean animations; boolean attempted;
        Decision(boolean animations) { this.animations = animations; }
    }
    public OpeningMonitor(OpeningManager manager, Supplier<PreferenceReader> preferences, Logger logger) {
        this.manager = manager; this.preferences = preferences; this.logger = logger;
        // Addon enable/reload never changes an opening that is already in progress.
        for (Opening opening : new ArrayList<>(manager.getOpenings())) decisions.put(opening, new Decision(true));
    }
    private boolean current(Opening opening) {
        Player player = opening.getPlayer();
        return player != null && player.isOnline() && manager.getOpening(player) == opening
            && opening.isRunning() && !opening.isCompleted();
    }
    public void run() {
        List<Opening> snapshot = new ArrayList<>(manager.getOpenings());
        Set<Opening> identities = Collections.newSetFromMap(new IdentityHashMap<>());
        identities.addAll(snapshot);
        decisions.keySet().removeIf(opening -> !identities.contains(opening) || !current(opening));
        for (Opening opening : snapshot) {
            if (!current(opening) || !"loginbonus".equals(opening.getCrate().getId())) continue;
            Decision decision = decisions.get(opening);
            if (decision == null) {
                boolean animations = true;
                try { animations = preferences.get().animationsEnabled(opening.getPlayer().getUniqueId()); }
                catch (RuntimeException | LinkageError ignored) { /* Failure defaults ON. */ }
                decision = new Decision(animations);
                decisions.put(opening, decision);
            }
            if (decision.animations || decision.attempted || !current(opening)) continue;
            // Mark before calling EC: an exception must never cause a second reward roll.
            decision.attempted = true;
            try { opening.instaRoll(); }
            catch (RuntimeException | LinkageError ex) {
                logger.warning("ログインボーナス演出の省略に失敗。このOpeningは再試行しません: " + ex.getClass().getSimpleName());
            }
        }
    }
    public void clear() { decisions.clear(); }
}
