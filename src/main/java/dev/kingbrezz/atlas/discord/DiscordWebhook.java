package dev.kingbrezz.atlas.discord;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public final class DiscordWebhook {
    private final AtlasPlugin plugin;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final AtomicInteger sent = new AtomicInteger();
    private volatile long windowStart = System.currentTimeMillis();
    private boolean enabled, punishEnabled;
    private String url, punishUrl;

    public DiscordWebhook(AtlasPlugin plugin) { this.plugin = plugin; load(); }

    public void load() {
        enabled = plugin.config.discord().getBoolean("enabled", false);
        url = plugin.config.discord().getString("webhook", "");
        punishEnabled = plugin.config.discord().getBoolean("punishments.enabled", false);
        punishUrl = plugin.config.discord().getString("punishments.webhook", url);
        plugin.scheduler.timer(() -> { sent.set(0); windowStart = System.currentTimeMillis(); },
                plugin.config.discord().getLong("cooldown-reset-ticks", 12000),
                plugin.config.discord().getLong("cooldown-reset-ticks", 12000));
    }

    private boolean allowed() {
        int max = plugin.config.discord().getInt("cooldown-max-webhooks", 80);
        return sent.incrementAndGet() <= max;
    }

    public void alert(Check c, PlayerData d, String verbose) {
        if (!enabled || url.isEmpty() || !allowed()) return;
        send(url, embed(plugin.config.discord().getString("embed-title", "Atlas Alert"),
                plugin.config.discord().getString("embed-color", "#ff3838"),
                plugin.config.discord().getStringList("violation-content"), c, d, verbose));
    }

    public void punishment(Check c, PlayerData d, String verbose) {
        if (!punishEnabled || punishUrl.isEmpty() || !allowed()) return;
        send(punishUrl, embed(plugin.config.discord().getString("punishments.embed-title", "Atlas Punishment"),
                plugin.config.discord().getString("punishments.embed-color", "#ff0000"),
                plugin.config.discord().getStringList("punishments.violation-content"), c, d, verbose));
    }

    public void test() {
        if (!enabled || url.isEmpty()) return;
        send(url, "{\"embeds\":[{\"title\":\"Atlas Test Alert\",\"color\":39168,\"description\":\"Webhook connectivity OK.\"}]}");
    }

    private String embed(String title, String color, List<String> content, Check c, PlayerData d, String verbose) {
        int rgb = Integer.parseInt(color.replace("#", ""), 16);
        StringBuilder desc = new StringBuilder();
        Map<String,String> ph = Map.of("player", d.name, "check", c.name, "violations", String.format("%.0f", d.state(c.name).vl),
                "vl", String.format("%.0f", d.state(c.name).vl), "version", d.clientVersion, "brand", d.brand,
                "ping", String.valueOf(d.ping), "tps", String.format("%.1f", plugin.tps.tps()),
                "verbose", verbose == null ? "" : verbose, "server", plugin.config.main().getString("settings.server-name", "Atlas"));
        for (String line : content) {
            for (var e : ph.entrySet()) line = line.replace("%" + e.getKey() + "%", e.getValue());
            desc.append(line).append("\\n");
        }
        return "{\"embeds\":[{\"title\":\"" + esc(title) + "\",\"color\":" + rgb
                + ",\"description\":\"" + esc(desc.toString()) + "\"}]}";
    }

    private void send(String webhook, String json) {
        plugin.scheduler.async(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(webhook))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(json)).build();
                http.sendAsync(req, HttpResponse.BodyHandlers.discarding());
            } catch (Exception ignored) {}
        });
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
