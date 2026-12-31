package dev.kingbrezz.atlas.engine;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.api.AtlasEvents;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.CheckState;
import dev.kingbrezz.atlas.data.PlayerData;
import org.bukkit.Bukkit;

import java.util.HashMap;
import java.util.Map;

public final class ViolationManager {
    private final AtlasPlugin plugin;
    public ViolationManager(AtlasPlugin plugin) { this.plugin = plugin; }

    public void process(Check check, PlayerData d, double add, String verbose) {
        long now = System.currentTimeMillis();
        if (plugin.config.main().getBoolean("settings.enable-api", false)) {
            AtlasEvents.FlagEvent ev = new AtlasEvents.FlagEvent(d, check, d.state(check.name).vl + add, verbose);
            Bukkit.getPluginManager().callEvent(ev);
            if (ev.isCancelled()) return;
        }
        CheckState s = d.state(check.name);
        s.flag(now, add);
        plugin.punishments.onFlag(check, d, add, verbose);
        if (check.config.punishable && s.vl >= check.config.maxViolations && !s.punishExecuted) {
            s.punishExecuted = true;
            for (String cmd : check.config.punishmentCommands)
                plugin.punishments.execute(check, d, cmd, verbose, check.config.broadcastPunishment);
        }
        if (s.vl >= check.config.dontAlertUntil && s.vl - s.lastAlertVl >= check.config.alertInterval) {
            s.lastAlertVl = s.vl; s.lastAlert = now;
            plugin.alerts.alert(check, d, verbose);
        }
        plugin.alerts.verbose(check, d, verbose);
        if (check.config.discordAlertInterval > 0 && s.flags % check.config.discordAlertInterval == 0)
            plugin.discord.alert(check, d, verbose);
        if (check.config.setback && check.category.equals("movement")) plugin.setbacks.setback(d);
        plugin.history.flag(check, d, verbose);
    }

    public void startDecay() {
        double mult = plugin.config.main().getDouble("simulation.setback-decay-multiplier", 0.999);
        plugin.scheduler.timer(() -> {
            for (PlayerData d : plugin.players.all().values())
                for (Map.Entry<String, CheckState> e : d.states().entrySet()) {
                    e.getValue().decay(mult);
                    e.getValue().buffer = Math.max(0, e.getValue().buffer - 0.05);
                }
        }, 20L, 20L);
    }
}
