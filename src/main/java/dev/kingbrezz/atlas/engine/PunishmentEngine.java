package dev.kingbrezz.atlas.engine;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.api.AtlasEvents;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import dev.kingbrezz.atlas.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PunishmentEngine {
    public static final class Cmd {
        public final double threshold; public final double interval; public final String action;
        public Cmd(double t, double i, String a) { threshold = t; interval = i; action = a; }
    }
    private static final class Group {
        int removeAfter = 300; final List<String> checks = new ArrayList<>(); final List<Cmd> cmds = new ArrayList<>();
        boolean matches(String name) {
            boolean match = false;
            for (String c : checks) {
                if (c.startsWith("!")) { if (name.equalsIgnoreCase(c.substring(1))) return false; }
                else if (name.toLowerCase().startsWith(c.toLowerCase())) match = true;
            }
            return match;
        }
    }
    private final AtlasPlugin plugin;
    private final Map<String, Group> groups = new HashMap<>();

    public PunishmentEngine(AtlasPlugin plugin) { this.plugin = plugin; load(); }

    public void load() {
        groups.clear();
        ConfigurationSection root = plugin.config.punishments().getConfigurationSection("Punishments");
        if (root == null) return;
        for (String key : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(key);
            if (s == null) continue;
            Group g = new Group();
            g.removeAfter = s.getInt("remove-violations-after", 300);
            g.checks.addAll(s.getStringList("checks"));
            for (String line : s.getStringList("commands")) {
                Cmd c = parse(line);
                if (c != null) g.cmds.add(c);
            }
            groups.put(key, g);
        }
    }

    /** Parses Grim-style "threshold:interval action". Pure — unit tested. */
    public static Cmd parse(String line) {
        if (line == null) return null;
        int sp = line.indexOf(' ');
        if (sp <= 0) return null;
        String head = line.substring(0, sp), action = line.substring(sp + 1).trim();
        int colon = head.indexOf(':');
        try {
            double t = Double.parseDouble(colon < 0 ? head : head.substring(0, colon));
            double i = colon < 0 ? 0 : Double.parseDouble(head.substring(colon + 1));
            return new Cmd(t, i, action);
        } catch (NumberFormatException e) { return null; }
    }

    public void onFlag(Check check, PlayerData d, double add, String verbose) {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Group> e : groups.entrySet()) {
            Group g = e.getValue();
            if (!g.matches(check.name)) continue;
            d.addGroupVl(e.getKey(), add, now, g.removeAfter);
            double vl = d.groupVl(e.getKey());
            for (Cmd c : g.cmds) {
                if (vl < c.threshold) continue;
                boolean fire = c.interval <= 0
                        ? d.groupOnce(e.getKey() + ":" + c.action)
                        : (vl - c.threshold) % c.interval < add;
                if (fire) execute(check, d, c.action, verbose, false);
            }
        }
    }

    public void execute(Check check, PlayerData d, String action, String verbose, boolean broadcast) {
        Player p = Bukkit.getPlayer(d.uuid);
        if (p == null) return;
        Map<String,String> ph = Map.of("player", d.name, "check", check.name, "check_name", check.name,
                "vl", String.format("%.0f", d.state(check.name).vl), "verbose", verbose == null ? "" : verbose,
                "ping", String.valueOf(d.ping), "tps", String.format("%.1f", plugin.tps.tps()),
                "version", d.clientVersion, "brand", d.brand, "server",
                plugin.config.main().getString("settings.server-name", "Atlas"));
        String resolved = Text.placeholders(action, ph);
        long delay = plugin.config.main().getLong("settings.punishment-delay", 0);
        Runnable dispatch = () -> {
            if (plugin.config.main().getBoolean("settings.enable-api", false)) {
                AtlasEvents.PunishEvent ev = new AtlasEvents.PunishEvent(d, check, resolved);
                Bukkit.getPluginManager().callEvent(ev);
                if (ev.isCancelled()) return;
            }
            switch (resolved) {
                case "[alert]" -> plugin.alerts.alert(check, d, verbose);
                case "[webhook]" -> plugin.discord.punishment(check, d, verbose);
                case "[proxy]" -> plugin.proxy.send(check, d, verbose);
                default -> {
                    plugin.scheduler.sync(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), resolved));
                    plugin.history.punishment(check, d, resolved);
                    if (broadcast) for (Player o : Bukkit.getOnlinePlayers())
                        if (o.hasPermission("atlas.alerts"))
                            o.sendMessage(plugin.lang.get("punishment-broadcast", o, ph));
                }
            }
        };
        if (delay > 0) plugin.scheduler.async(() -> {
            try { Thread.sleep(delay); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
            dispatch.run();
        }); else dispatch.run();
    }
}
