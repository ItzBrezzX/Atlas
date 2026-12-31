package dev.kingbrezz.atlas.data;

import dev.kingbrezz.atlas.AtlasPlugin;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerDataManager {
    private final AtlasPlugin plugin;
    private final Map<UUID, PlayerData> map = new ConcurrentHashMap<>();
    public PlayerDataManager(AtlasPlugin plugin) { this.plugin = plugin; }

    public PlayerData join(Player p) {
        PlayerData d = new PlayerData(p);
        d.alerts = plugin.config.main().getBoolean("settings.toggle-alerts-on-join", true) && p.hasPermission("atlas.alerts");
        d.exempt("join", plugin.config.main().getInt("settings.join-check-wait-ticks", 60));
        map.put(p.getUniqueId(), d);
        plugin.tick.start(p, d);
        return d;
    }
    public void quit(Player p) {
        PlayerData d = map.remove(p.getUniqueId());
        if (d != null) plugin.tick.stop(p);
    }
    public PlayerData get(Player p) { return p == null ? null : map.get(p.getUniqueId()); }
    public PlayerData get(UUID id) { return map.get(id); }
    public Map<UUID, PlayerData> all() { return map; }
}
