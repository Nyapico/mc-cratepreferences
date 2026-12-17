package net.domcraft.domcratepreferences.hook;
import java.util.UUID;
import net.domcraft.domcratepreferences.PreferenceReader;
import net.domcraft.domsettings.api.*;
import org.bukkit.plugin.Plugin;
public final class DomSettingsPreferences implements PreferenceReader {
    public static final String KEY = "domcratepreferences:loginbonus_animation";
    private final DomSettingsApi api;
    public DomSettingsPreferences(Plugin owner) {
        api = DomSettings.api();
        if (api != null) api.register(SettingDefinition.builder(KEY).owner(owner.getName())
            .displayName("ログインボーナスの演出").category(SettingCategory.DISPLAY).defaultValue(true).build());
    }
    public boolean animationsEnabled(UUID playerId) {
        return api == null || !api.isCached(playerId) || api.getOrDefault(playerId, KEY, true);
    }
    public void detach() { if (api != null) api.unregister(KEY); }
}
