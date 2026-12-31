package dev.kingbrezz.atlas.check;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.config.CheckConfig;
import dev.kingbrezz.atlas.data.CheckState;
import dev.kingbrezz.atlas.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public abstract class Check {
    protected final AtlasPlugin plugin;
    public final String name, category, configKey, description;
    public CheckConfig config = new CheckConfig();
    private boolean runtimeDisabled;

    protected Check(AtlasPlugin plugin, String name, String category, String configKey, String description) {
        this.plugin = plugin; this.name = name; this.category = category;
        this.configKey = configKey; this.description = description;
    }

    public void reload() {
        config = CheckConfig.from(plugin.config.main().getConfigurationSection("checks." + category + "." + configKey));
    }
    public boolean enabled() { return config.enabled && !runtimeDisabled; }
    public void setRuntimeDisabled(boolean d) { runtimeDisabled = d; }

    public boolean canFlag(PlayerData d) {
        if (!enabled() || d == null) return false;
        Player p = Bukkit.getPlayer(d.uuid);
        if (p == null) return false;
        if (p.hasPermission("atlas.bypass") || p.hasPermission("atlas.bypass." + name.toLowerCase())) return false;
        if (d.ticksExisted < plugin.config.main().getInt("settings.min-ticks-existed", 5)) return false;
        if (d.anyExempt("join", "teleport", "respawn", "world", "dead")) return false;
        if (d.ping > config.maximumPing) return false;
        if (plugin.tps.tps() < config.minimumTps) return false;
        switch (p.getGameMode()) { case CREATIVE: case SPECTATOR: return false; default: }
        if (category.equals("movement") && d.anyExempt("velocity", "flight", "elytra", "vehicle", "chunk")) return false;
        if (category.equals("movement") && (d.gliding || d.flying || p.isInsideVehicle())) return false;
        return true;
    }

    public void flag(PlayerData d, String verbose) { flag(d, 1.0, verbose); }
    public void flag(PlayerData d, double add, String verbose) {
        if (!canFlag(d)) return;
        plugin.violations.process(this, d, add, verbose);
    }
    /** Accumulating buffer with decay; returns true when threshold reached. */
    public boolean buffer(PlayerData d, double add) {
        CheckState s = d.state(name);
        s.buffer = Math.max(0, s.buffer * config.bufferMultiple + add - config.bufferDecay);
        return s.buffer >= config.bufferMax;
    }
    public void reward(PlayerData d) { CheckState s = d.state(name); s.buffer = Math.max(0, s.buffer - config.bufferDecay); }
}
