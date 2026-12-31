package dev.kingbrezz.atlas.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Collections;
import java.util.List;

public final class CheckConfig {
    public boolean enabled = true, punishable = false, setback = false, broadcastPunishment = false;
    public double maxViolations = 20, alertInterval = 1, dontAlertUntil = 1, maximumPing = 1500, minimumTps = 17.0;
    public double bufferMax = 5, bufferMultiple = 0.5, bufferDecay = 0.5;
    public int discordAlertInterval = 5;
    public List<String> punishmentCommands = Collections.emptyList();

    public static CheckConfig from(ConfigurationSection s) {
        CheckConfig c = new CheckConfig();
        if (s == null) return c;
        c.enabled = s.getBoolean("enabled", true);
        c.punishable = s.getBoolean("punishable", false);
        c.setback = s.getBoolean("setback", false);
        c.broadcastPunishment = s.getBoolean("broadcast-punishment", false);
        c.maxViolations = s.getDouble("max-violations", 20);
        c.alertInterval = s.getDouble("alert-interval", 1);
        c.dontAlertUntil = s.getDouble("dont-alert-until", 1);
        c.maximumPing = s.getDouble("maximum-ping", 1500);
        c.minimumTps = s.getDouble("minimum-tps", 17.0);
        c.discordAlertInterval = s.getInt("discord-alert-interval", 5);
        ConfigurationSection b = s.getConfigurationSection("buffer");
        if (b != null) {
            c.bufferMax = b.getDouble("max", 5);
            c.bufferMultiple = b.getDouble("multiple", 0.5);
            c.bufferDecay = b.getDouble("decay", 0.5);
        }
        c.punishmentCommands = s.getStringList("punishment-commands");
        return c;
    }
}
