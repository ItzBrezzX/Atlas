package dev.kingbrezz.atlas.command;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.CheckState;
import dev.kingbrezz.atlas.data.PlayerData;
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
    private final AtlasPlugin plugin;
    private static final List<String> SUBS = Arrays.asList("help","alerts","verbose","reload","profile","violations",
            "cps","connection","top","freeze","reset","checks","disablecheck","testalert","logs","knockback","rotate","shuffle","ban");
    public AtlasCommand(AtlasPlugin plugin) { this.plugin = plugin; }

    private boolean noPerm(CommandSender s) { s.sendMessage(plugin.lang.get("no-permission", s instanceof Player p ? p : null, Map.of())); return true; }
    private PlayerData target(CommandSender s, String arg) {
        Player t = Bukkit.getPlayerExact(arg);
        PlayerData d = t == null ? null : plugin.players.get(t);
        if (d == null) s.sendMessage(plugin.lang.get("player-not-found", s instanceof Player p ? p : null, Map.of()));
        return d;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        Player sp = s instanceof Player p ? p : null;
        if (cmd.getName().equalsIgnoreCase("alerts")) { toggleAlerts(s, sp); return true; }
        if (cmd.getName().equalsIgnoreCase("verbose")) { toggleVerbose(s, sp); return true; }
        if (args.length == 0) { help(s); return true; }
        String sub = args[0].toLowerCase();
        switch (sub) {
            case "help" -> help(s);
            case "alerts" -> { if (!s.hasPermission("atlas.alerts")) { noPerm(s); return true; } toggleAlerts(s, sp); }
            case "verbose" -> { if (!s.hasPermission("atlas.verbose")) { noPerm(s); return true; } toggleVerbose(s, sp); }
            case "reload" -> {
                if (!s.hasPermission("atlas.reload")) { noPerm(s); return true; }
                plugin.config.load(); plugin.checks.reload(); plugin.punishments.load(); plugin.discord.load();
                s.sendMessage(plugin.lang.get("reload-done", sp, Map.of()));
            }
            case "profile" -> {
                if (!s.hasPermission("atlas.profile")) { noPerm(s); return true; }
                if (args.length < 2) { s.sendMessage("/atlas profile <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                for (String l : plugin.lang.list("profile", sp, Map.of("player", d.name, "ping", String.valueOf(d.ping),
                        "version", d.clientVersion, "brand", d.brand, "cps", String.format("%.1f", cps(d)),
                        "sensitivity", d.sensitivityEstimate < 0 ? "?" : String.format("%.0f", d.sensitivityEstimate),
                        "total", String.format("%.0f", d.totalVl())))) s.sendMessage(l);
            }
            case "violations" -> {
                if (!s.hasPermission("atlas.violations")) { noPerm(s); return true; }
                if (args.length < 2) { s.sendMessage("/atlas violations <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                for (Map.Entry<String, CheckState> e : d.states().entrySet())
                    if (e.getValue().vl >= 1)
                        s.sendMessage(plugin.lang.get("violations-line", sp, Map.of("check", e.getKey(),
                                "vl", String.format("%.0f", e.getValue().vl))));
            }
            case "cps" -> {
                if (!s.hasPermission("atlas.cps")) { noPerm(s); return true; }
                if (args.length < 2) { s.sendMessage("/atlas cps <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                s.sendMessage(plugin.lang.get("cps", sp, Map.of("player", d.name, "cps", String.format("%.1f", cps(d)))));
            }
            case "connection" -> {
                if (!s.hasPermission("atlas.connection")) { noPerm(s); return true; }
                if (args.length < 2) { s.sendMessage("/atlas connection <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                for (String l : plugin.lang.list("connection", sp, Map.of("player", d.name, "ping", String.valueOf(d.ping),
                        "version", d.clientVersion, "brand", d.brand,
                        "last-packet", String.valueOf(System.currentTimeMillis() - d.lastPacket)))) s.sendMessage(l);
            }
            case "top" -> {
                if (!s.hasPermission("atlas.top")) { noPerm(s); return true; }
                plugin.history.top(list -> list.forEach(s::sendMessage));
            }
            case "logs" -> {
                if (!s.hasPermission("atlas.logs")) { noPerm(s); return true; }
                if (args.length < 2) { s.sendMessage("/atlas logs <player> [page]"); return true; }
                int page = args.length > 2 ? parseInt(args[2], 1) : 1;
                plugin.history.logs(args[1], page, list -> {
                    if (list.isEmpty()) s.sendMessage(plugin.lang.get("no-logs", sp, Map.of("player", args[1])));
                    else list.forEach(s::sendMessage);
                });
            }
            case "freeze" -> {
                if (!s.hasPermission("atlas.freeze")) { noPerm(s); return true; }
                if (args.length < 2) { s.sendMessage("/atlas freeze <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                d.frozen = !d.frozen;
                s.sendMessage(plugin.lang.get(d.frozen ? "frozen" : "unfrozen", sp, Map.of("player", d.name)));
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t != null && d.frozen) t.sendMessage(plugin.lang.get("freeze-notice", t, Map.of()));
            }
            case "reset" -> {
                if (!s.hasPermission("atlas.reset")) { noPerm(s); return true; }
                if (args.length < 2) { s.sendMessage("/atlas reset <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                d.states().values().forEach(CheckState::reset);
                s.sendMessage(plugin.lang.get("reset-done", sp, Map.of("player", d.name)));
            }
            case "checks" -> {
                if (!s.hasPermission("atlas.checks")) { noPerm(s); return true; }
                s.sendMessage(plugin.checks.all().stream()
                        .map(c -> (c.enabled() ? "§a" : "§c") + c.name + " §7(" + c.category + ")")
                        .collect(Collectors.joining("§8, ")));
            }
            case "disablecheck" -> {
                if (!s.hasPermission("atlas.disablecheck")) { noPerm(s); return true; }
                if (args.length < 2) { s.sendMessage("/atlas disablecheck <check>"); return true; }
                Check c = plugin.checks.byName(args[1]);
                if (c == null) { s.sendMessage(plugin.lang.get("unknown-check", sp, Map.of())); return true; }
                c.setRuntimeDisabled(!c.enabled());
                s.sendMessage(plugin.lang.get("check-disabled", sp, Map.of("check", c.name)));
            }
            case "testalert" -> {
                if (!s.hasPermission("atlas.testalert")) { noPerm(s); return true; }
                Check c = plugin.checks.all().get(0);
                if (sp != null) { PlayerData d = plugin.players.get(sp); if (d != null) plugin.alerts.alert(c, d, "test"); }
                plugin.discord.test();
                s.sendMessage(plugin.lang.get("testalert-sent", sp, Map.of()));
            }
            case "knockback" -> {
                if (!s.hasPermission("atlas.knockback")) { noPerm(s); return true; }
                if (args.length < 2) { s.sendMessage("/atlas knockback <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                Player t = Bukkit.getPlayerExact(args[1]);
                plugin.scheduler.player(t, () -> t.setVelocity(new org.bukkit.util.Vector(
                        (Math.random() - 0.5) * 2, 0.5, (Math.random() - 0.5) * 2)));
            }
            case "rotate" -> {
                if (!s.hasPermission("atlas.rotate")) { noPerm(s); return true; }
                if (args.length < 2) { s.sendMessage("/atlas rotate <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                Player t = Bukkit.getPlayerExact(args[1]);
                plugin.scheduler.player(t, () -> {
                    var loc = t.getLocation(); loc.setYaw((float) (Math.random() * 360)); t.teleport(loc);
                });
            }
            case "shuffle" -> {
                if (!s.hasPermission("atlas.shuffle")) { noPerm(s); return true; }
                if (args.length < 2) { s.sendMessage("/atlas shuffle <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                Player t = Bukkit.getPlayerExact(args[1]);
                plugin.scheduler.player(t, () -> {
                    var inv = t.getInventory();
                    for (int i = 0; i < 9; i++) {
                        int j = (int) (Math.random() * 9);
                        var a = inv.getItem(i); var b = inv.getItem(j);
                        inv.setItem(i, b); inv.setItem(j, a);
                    }
                });
            }
            case "ban" -> {
                if (!s.hasPermission("atlas.ban")) { noPerm(s); return true; }
                if (args.length < 2) { s.sendMessage("/atlas ban <player>"); return true; }
                PlayerData d = target(s, args[1]); if (d == null) return true;
                Check c = plugin.checks.byName("Reach");
                for (String cmdLine : plugin.config.main().getStringList("commands.ban.commands"))
                    plugin.punishments.execute(c, d, cmdLine, "manual", true);
            }
            default -> s.sendMessage(plugin.lang.get("unknown-command", sp, Map.of()));
        }
        return true;
    }

    private void help(CommandSender s) {
        Player sp = s instanceof Player p ? p : null;
        plugin.lang.list("help", sp, Map.of()).forEach(s::sendMessage);
    }
    private void toggleAlerts(CommandSender s, Player sp) {
        if (sp == null) { s.sendMessage(plugin.lang.get("console-target", null, Map.of())); return; }
        PlayerData d = plugin.players.get(sp); if (d == null) return;
        d.alerts = !d.alerts;
        s.sendMessage(plugin.lang.get(d.alerts ? "alerts-on" : "alerts-off", sp, Map.of()));
    }
    private void toggleVerbose(CommandSender s, Player sp) {
        if (sp == null) { s.sendMessage(plugin.lang.get("console-target", null, Map.of())); return; }
        PlayerData d = plugin.players.get(sp); if (d == null) return;
        d.verbose = !d.verbose;
        s.sendMessage(plugin.lang.get(d.verbose ? "verbose-on" : "verbose-off", sp, Map.of()));
    }
    private double cps(PlayerData d) {
        synchronized (d.swings) {
            if (d.swings.size() < 2) return 0;
            long first = d.swings.peekFirst(), last = d.swings.peekLast();
            return (d.swings.size() - 1) * 1000.0 / Math.max(1, last - first);
        }
    }
    private int parseInt(String s, int def) { try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; } }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] args) {
        if (args.length == 1) return StringUtil.copyPartialMatches(args[0], SUBS, new ArrayList<>());
        if (args.length == 2 && Arrays.asList("profile","violations","cps","connection","freeze","reset","logs","knockback","rotate","shuffle","ban").contains(args[0].toLowerCase()))
            return StringUtil.copyPartialMatches(args[1], Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()), new ArrayList<>());
        if (args.length == 2 && args[0].equalsIgnoreCase("disablecheck"))
            return StringUtil.copyPartialMatches(args[1], plugin.checks.all().stream().map(c -> c.name).collect(Collectors.toList()), new ArrayList<>());
        return new ArrayList<>();
    }
}
