package dev.kingbrezz.atlas.engine;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public final class SetbackManager {
    private final AtlasPlugin plugin;
    public SetbackManager(AtlasPlugin plugin) { this.plugin = plugin; }

    public void updateSafe(PlayerData d, Location loc, boolean ground, boolean liquid, boolean climbing) {
        if (ground && !liquid && !climbing) d.safe = loc.clone();
    }

    public void setback(PlayerData d) {
        Player p = Bukkit.getPlayer(d.uuid);
        if (p == null || d.safe == null) return;
        if (plugin.config.main().getBoolean("settings.dont-setback-lower-positions", false)
                && d.safe.getY() < p.getLocation().getY() - 1.0) return;
        Location to = d.safe.clone();
        to.setYaw(p.getLocation().getYaw()); to.setPitch(p.getLocation().getPitch());
        d.exempt("teleport", 40);
        plugin.scheduler.player(p, () -> p.teleport(to));
    }
}
