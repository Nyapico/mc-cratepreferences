package net.domcraft.domcratepreferences;
import org.bukkit.event.*;
import org.bukkit.event.server.*;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import su.nightexpress.excellentcrates.CratesAPI;
public final class DomCratePreferencesPlugin extends JavaPlugin implements Listener {
    private PreferenceReader preferences = PreferenceReader.ON;
    private OpeningMonitor monitor;
    private BukkitTask task;
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
        attachSettings();
        Plugin ec = getServer().getPluginManager().getPlugin("ExcellentCrates");
        if (ec == null || !ec.isEnabled() || !"6.6.1".equals(ec.getDescription().getVersion())) {
            getLogger().warning("確認済みのExcellentCrates 6.6.1ではないため、通常の演出を維持します。");
            return;
        }
        try {
            if (!CratesAPI.isLoaded()) { getLogger().warning("ExcellentCrates API未準備のため通常の演出を維持します。"); return; }
            monitor = new OpeningMonitor(CratesAPI.getPlugin().getOpeningManager(), () -> preferences, getLogger());
            task = getServer().getScheduler().runTaskTimer(this, () -> {
                try { monitor.run(); }
                catch (RuntimeException | LinkageError ex) {
                    getLogger().warning("ExcellentCrates APIとの不整合で演出省略を停止します: " + ex.getClass().getSimpleName());
                    task.cancel(); monitor.clear();
                }
            }, 1L, 1L);
        } catch (RuntimeException | LinkageError ex) {
            getLogger().warning("ExcellentCrates APIを利用できないため通常の演出を維持します。");
        }
    }
    private void attachSettings() {
        if (preferences == PreferenceReader.ON && getServer().getPluginManager().isPluginEnabled("domsettings")) {
            try { preferences = new net.domcraft.domcratepreferences.hook.DomSettingsPreferences(this); }
            catch (RuntimeException | LinkageError ex) { getLogger().warning("設定APIを利用できないため演出ONを使用します。"); }
        }
    }
    @EventHandler public void dependencyEnabled(PluginEnableEvent event) {
        if (event.getPlugin().getName().equalsIgnoreCase("domsettings")) attachSettings();
    }
    @EventHandler public void dependencyDisabled(PluginDisableEvent event) {
        if (event.getPlugin().getName().equalsIgnoreCase("domsettings")) preferences = PreferenceReader.ON;
        if (event.getPlugin().getName().equals("ExcellentCrates") && task != null) { task.cancel(); monitor.clear(); }
    }
    public void onDisable() {
        if (task != null) task.cancel();
        if (monitor != null) monitor.clear();
        try { preferences.detach(); } catch (RuntimeException | LinkageError ignored) {}
        preferences = PreferenceReader.ON;
    }
}
