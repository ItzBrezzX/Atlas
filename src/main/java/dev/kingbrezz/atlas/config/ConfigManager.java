package dev.kingbrezz.atlas.config;

import dev.kingbrezz.atlas.AtlasPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class ConfigManager {
    public static final String[] LANGS = {"en","id","es","de","fr","pt","ru","zh","ja","tr"};
    private final AtlasPlugin plugin;
    private FileConfiguration main, punishments, discord;
    private final List<FileConfiguration> messages = new ArrayList<>();

    public ConfigManager(AtlasPlugin plugin) { this.plugin = plugin; }

    public void load() {
        plugin.getDataFolder().mkdirs();
        main = load("config.yml");
        punishments = load("punishments.yml");
        discord = load("discord.yml");
        messages.clear();
        for (String l : LANGS) messages.add(load("lang/messages_" + l + ".yml"));
    }

    private FileConfiguration load(String name) {
        File f = new File(plugin.getDataFolder(), name);
        if (!f.exists()) {
            f.getParentFile().mkdirs();
            try { plugin.saveResource(name, false); } catch (IllegalArgumentException ignored) {}
        }
        return YamlConfiguration.loadConfiguration(f);
    }

    public FileConfiguration main() { return main; }
    public FileConfiguration punishments() { return punishments; }
    public FileConfiguration discord() { return discord; }
    public FileConfiguration messages(int idx) { return messages.get(Math.max(0, Math.min(idx, messages.size()-1))); }
    public int langIndex(String locale) {
        if (locale == null) return 0;
        String l = locale.toLowerCase().split("_")[0];
        for (int i = 0; i < LANGS.length; i++) if (LANGS[i].equals(l)) return i;
        return 0;
    }
}
