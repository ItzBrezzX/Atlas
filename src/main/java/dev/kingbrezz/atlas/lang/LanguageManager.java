package dev.kingbrezz.atlas.lang;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.config.ConfigManager;
import dev.kingbrezz.atlas.util.Text;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class LanguageManager {
    private final AtlasPlugin plugin;
    public LanguageManager(AtlasPlugin plugin) { this.plugin = plugin; }

    public String raw(String key, int lang) {
        FileConfiguration c = plugin.config.messages(lang);
        String v = c.getString(key);
        if (v == null) v = plugin.config.messages(0).getString(key, key);
        return v;
    }
    public String get(String key, Player p, Map<String,String> ph) {
        int lang = plugin.config.langIndex(p == null ? null : p.getLocale());
        return Text.placeholders(Text.color(raw(key, lang)), ph);
    }
    public List<String> list(String key, Player p, Map<String,String> ph) {
        int lang = plugin.config.langIndex(p == null ? null : p.getLocale());
        List<String> l = plugin.config.messages(lang).getStringList(key);
        if (l.isEmpty()) l = plugin.config.messages(0).getStringList(key);
        return l.stream().map(s -> Text.placeholders(Text.color(s), ph)).collect(Collectors.toList());
    }
    public String prefix(Player p) { return get("prefix", p, Map.of()); }
    public int count() { return ConfigManager.LANGS.length; }
}
