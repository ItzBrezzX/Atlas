package dev.kingbrezz.atlas.command;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import dev.kingbrezz.atlas.lang.LanguageManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class AtlasCommand implements CommandExecutor, TabExecutor {

    private final Atlas plugin;

    private static final List<String> SUBS = Arrays.asList(
            "help", "alerts", "verbose", "reload", "profile", "violations", "cps", "connection",
            "top", "logs", "freeze", "reset", "checks", "enablecheck", "disablecheck", "testalert",
            "knockback", "rotate", "shuffle", "ban", "jday", "codex", "spectate", "debug");

    private static final List<String> PLAYER_SUBS = Arrays.asList(
            "profile", "violations", "cps", "connection", "freeze", "reset", "logs",
            "knockback", "rotate", "shuffle", "ban", "spectate", "debug");

    public AtlasCommand(Atlas plugin) { this.plugin = plugin; }

    // ---------- helpers ----------
    private String L(String key, Player p) { return plugin.lang.legacy(plugin.lang.get(key, p)); }
    private String L(String key, Player p, Map<String, String> ph) {
        return plugin.lang.legacy(LanguageManager.place(plugin.lang.get(key, p), ph));
    }
    private boolean noPerm(CommandSender s) { s.sendMessage(L("no-permission", s instanceof Player p ? p : null)); return true; }
    private boolean need(CommandSender s, String perm) { return !s.hasPermission(perm) && noPerm(s); }
    private PlayerData target(CommandSender s, String name) {
        Player t = Bukkit.getPlayerExact(name);
        PlayerData d = t == null ? null : plugin.players.get(t);
        if (d == null) s.sendMessage(L("player-not-found", s instanceof Player p ? p : null));
        return d;
    }
    private void sendList(CommandSender s, List<String> raw) { raw.forEach(x -> s.sendMessage(plugin.lang.legacy(x))); }
    private int parseInt(String s, int def) { try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; } }
    private double cps(PlayerData d) {
        synchronized (d.swings) {
            if (d.swings.size() < 2) return 0;
            long first = d.swings.get(0), last = d.swings.get(d.swings.size() - 1);
            return (d.swings.size() - 1) * 1000.0 / Math.max(1, last - first);
        }
    }

    // ---------- executor ----------
    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        Player sp = s instanceof Player p ? p : null;

        if (cmd.getName().equalsIgnoreCase("alerts")) { toggleAlerts(s, sp); return true; }
        if (cmd.getName().equalsIgnoreCase("verbose")) { toggleVerbose(s, sp); return true; }
        if (args.length == 0) { help(s); return true; }

        switch (args[0].toLowerCase()) {
            case "help" -> help(s);

            case "alerts" -> { if (need(s, "atlas.alerts")) return true; toggleAlerts(s, sp); }
            case "verbose" -> { if (need(s, "atlas.verbose")) return true; toggleVerbose(s, sp); }

            case "reload" -> {
                if (need(s, "atlas.reload")) return true;
                plugin.config.load(); plugin.registry.reload(); plugin.punishments.load(); plugin.discord.load(); plugin.netty.reload();
                s.sendMessage(L("reload-done", sp));
            }

            case "profile" -> {
                if (need(s, "atlas.profile")) return true;
                if (args.length < 2) { s.sendMessage("/atlas profile <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                Map<String, String> ph = Map.of(
                        "player", d.name, "ping", String.valueOf(d.ping), "version", d.version, "brand", d.brand,
                        "cps", String.format("%.1f", cps(d)),
                        "sensitivity", d.sensitivity < 0 ? "?" : String.format("%.0f", d.sensitivity),
                        "total", String.format("%.0f", d.totalVl()));
                for (String line : plugin.lang.list("profile", sp))
                    s.sendMessage(plugin.lang.legacy(LanguageManager.place(line, ph)));
            }

            case "violations" -> {
                if (need(s, "atlas.violations")) return true;
                if (args.length < 2) { s.sendMessage("/atlas violations <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                boolean any = false;
                for (var e : d.states().entrySet()) {
                    if (e.getValue().vl < 1) continue;
                    any = true;
                    s.sendMessage(L("violations-line", sp, Map.of("check", e.getKey(), "vl", String.format("%.0f", e.getValue().vl))));
                }
                if (!any) s.sendMessage(L("no-logs", sp, Map.of("player", d.name)));
            }

            case "cps" -> {
                if (need(s, "atlas.cps")) return true;
                if (args.length < 2) { s.sendMessage("/atlas cps <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                s.sendMessage(L("cps", sp, Map.of("player", d.name, "cps", String.format("%.1f", cps(d)))));
            }

            case "connection" -> {
                if (need(s, "atlas.connection")) return true;
                if (args.length < 2) { s.sendMessage("/atlas connection <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                Map<String, String> ph = Map.of(
                        "player", d.name, "ping", String.valueOf(d.ping), "version", d.version, "brand", d.brand,
                        "last-packet", String.valueOf(System.currentTimeMillis() - d.lastPacket));
                for (String line : plugin.lang.list("connection", sp))
                    s.sendMessage(plugin.lang.legacy(LanguageManager.place(line, ph)));
            }

            case "top" -> {
                if (need(s, "atlas.top")) return true;
                plugin.log.top(list -> { if (list.isEmpty()) s.sendMessage(L("no-logs", sp, Map.of("player", "-"))); else sendList(s, list); });
            }

            case "logs" -> {
                if (need(s, "atlas.logs")) return true;
                if (args.length < 2) { s.sendMessage("/atlas logs <player> [page]"); return true; }
                int page = args.length > 2 ? parseInt(args[2], 1) : 1;
                plugin.log.logs(args[1], page, list -> {
                    if (list.isEmpty()) s.sendMessage(L("no-logs", sp, Map.of("player", args[1])));
                    else sendList(s, list);
                });
            }

            case "freeze" -> {
                if (need(s, "atlas.freeze")) return true;
                if (args.length < 2) { s.sendMessage("/atlas freeze <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                plugin.intervention.freeze(d, !d.frozen);
                s.sendMessage(L(d.frozen ? "frozen" : "unfrozen", sp, Map.of("player", d.name)));
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t != null && d.frozen) t.sendMessage(L("freeze-notice", t));
            }

            case "reset" -> {
                if (need(s, "atlas.reset")) return true;
                if (args.length < 2) { s.sendMessage("/atlas reset <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                d.states().values().forEach(PlayerData.State::reset);
                s.sendMessage(L("reset-done", sp, Map.of("player", d.name)));
            }

            case "checks" -> { if (need(s, "atlas.checks")) return true; sendList(s, plugin.codex.list()); }

            case "enablecheck", "disablecheck" -> {
                if (need(s, "atlas.enablecheck")) return true;
                if (args.length < 2) { s.sendMessage("/atlas " + args[0] + " <check>"); return true; }
                Check c = plugin.registry.get(args[1]);
                if (c == null) { s.sendMessage(L("unknown-check", sp)); return true; }
                c.disabled(args[0].equalsIgnoreCase("disablecheck"));
                s.sendMessage(L("check-disabled", sp, Map.of("check", c.name)));
            }

            case "testalert" -> {
                if (need(s, "atlas.testalert")) return true;
                Check c = plugin.registry.all().iterator().next();
                if (sp != null) { PlayerData d = plugin.players.get(sp); if (d != null) plugin.alerts.alert(c, d, "test"); }
                plugin.discord.test();
                s.sendMessage(L("testalert-sent", sp));
            }

            case "knockback" -> {
                if (need(s, "atlas.knockback")) return true;
                if (args.length < 2) { s.sendMessage("/atlas knockback <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                plugin.intervention.knockback(Bukkit.getPlayerExact(args[1]));
            }

            case "rotate" -> {
                if (need(s, "atlas.rotate")) return true;
                if (args.length < 2) { s.sendMessage("/atlas rotate <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                plugin.intervention.rotate(Bukkit.getPlayerExact(args[1]));
            }

            case "shuffle" -> {
                if (need(s, "atlas.shuffle")) return true;
                if (args.length < 2) { s.sendMessage("/atlas shuffle <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                plugin.intervention.shuffle(Bukkit.getPlayerExact(args[1]));
            }

            case "ban" -> {
                if (need(s, "atlas.ban")) return true;
                if (args.length < 2) { s.sendMessage("/atlas ban <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                Check c = plugin.registry.get("Reach");
                for (String line : plugin.config.main().getStringList("commands.ban.commands"))
                    plugin.punishments.execute(c, d, line, "manual", true);
            }

            case "jday" -> {
                if (need(s, "atlas.jday")) return true;
                if (args.length < 2) { s.sendMessage("/atlas jday add|remove|execute|list [player]"); return true; }
                switch (args[1].toLowerCase()) {
                    case "add" -> { if (args.length > 2) { plugin.intervention.jdayAdd(args[2]); s.sendMessage(L("frozen", sp, Map.of("player", args[2]))); } }
                    case "remove" -> { if (args.length > 2) { plugin.intervention.jdayRemove(args[2]); s.sendMessage(L("unfrozen", sp, Map.of("player", args[2]))); } }
                    case "execute" -> plugin.intervention.jdayExecute();
                    case "list" -> s.sendMessage(String.join(", ", plugin.intervention.jdayList()));
                    default -> s.sendMessage("/atlas jday add|remove|execute|list [player]");
                }
            }

            case "codex" -> {
                if (need(s, "atlas.codex")) return true;
                if (args.length < 2) { sendList(s, plugin.codex.list()); return true; }
                sendList(s, plugin.codex.describe(args[1]));
            }

            case "spectate" -> {
                if (need(s, "atlas.spectate")) return true;
                if (sp == null) { s.sendMessage(L("console-target", null)); return true; }
                if (args.length < 2) { s.sendMessage("/atlas spectate <player>"); return true; }
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t == null) { s.sendMessage(L("player-not-found", sp)); return true; }
                plugin.scheduler.player(sp, () -> sp.teleport(t.getLocation()));
            }

            case "debug" -> {
                if (need(s, "atlas.debug")) return true;
                if (args.length < 2) { s.sendMessage("/atlas debug <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                s.sendMessage(plugin.lang.legacy(
                        "<gray>ticks=</gray>" + d.ticks +
                        " <gray>ping=</gray>" + d.ping +
                        " <gray>brand=</gray>" + d.brand +
                        " <gray>vl=</gray>" + String.format("%.1f", d.totalVl()) +
                        " <gray>timerBal=</gray>" + String.format("%.0f", d.moveBalance) +
                        " <gray>packets/s=</gray>" + d.packetsSec.get() +
                        " <gray>frozen=</gray>" + d.frozen));
            }

            default -> s.sendMessage(L("unknown-command", sp));
        }
        return true;
    }

    private void help(CommandSender s) {
        Player sp = s instanceof Player p ? p : null;
        sendList(s, plugin.lang.list("help", sp));
    }

    private void toggleAlerts(CommandSender s, Player sp) {
        if (sp == null) { s.sendMessage(L("console-target", null)); return; }
        PlayerData d = plugin.players.get(sp); if (d == null) return;
        d.alerts = !d.alerts;
        s.sendMessage(L(d.alerts ? "alerts-on" : "alerts-off", sp));
    }

    private void toggleVerbose(CommandSender s, Player sp) {
        if (sp == null) { s.sendMessage(L("console-target", null)); return; }
        PlayerData d = plugin.players.get(sp); if (d == null) return;
        d.verbose = !d.verbose;
        s.sendMessage(L(d.verbose ? "verbose-on" : "verbose-off", sp));
    }

    // ---------- tab complete ----------
    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] args) {
        if (args.length == 1)
            return StringUtil.copyPartialMatches(args[0], SUBS, new ArrayList<>());
        if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (PLAYER_SUBS.contains(sub))
                return StringUtil.copyPartialMatches(args[1],
                        Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()), new ArrayList<>());
            if (sub.equals("enablecheck") || sub.equals("disablecheck") || sub.equals("codex"))
                return StringUtil.copyPartialMatches(args[1],
                        plugin.registry.all().stream().map(c -> c.name).collect(Collectors.toList()), new ArrayList<>());
            if (sub.equals("jday"))
                return StringUtil.copyPartialMatches(args[1], Arrays.asList("add", "remove", "execute", "list"), new ArrayList<>());
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("jday")
                && (args[1].equalsIgnoreCase("add") || args[1].equalsIgnoreCase("remove")))
            return StringUtil.copyPartialMatches(args[2],
                    Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()), new ArrayList<>());
        return new ArrayList<>();
    }
}
