package dev.kingbrezz.atlas.listener;

import com.google.common.io.ByteStreams;
import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.data.PlayerData;
import dev.kingbrezz.atlas.util.WorldUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.*;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.nio.charset.StandardCharsets;

public final class ConnectionListener implements Listener, PluginMessageListener {
    private final AtlasPlugin plugin;
    public ConnectionListener(AtlasPlugin plugin) {
        this.plugin = plugin;
        plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, "minecraft:brand", this);
        plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, "MC|Brand", this);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) { plugin.players.join(e.getPlayer()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) { plugin.players.quit(e.getPlayer()); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        PlayerData d = plugin.players.get(e.getPlayer());
        if (d != null) { d.exempt("teleport", 40); d.safe = null; d.pendingVelocity = null; }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent e) {
        PlayerData d = plugin.players.get(e.getPlayer());
        if (d != null) { d.exempt("respawn", 40); d.safe = null; }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        PlayerData d = plugin.players.get(e.getPlayer());
        if (d != null) { d.exempt("world", 60); d.safe = null; }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onVelocity(PlayerVelocityEvent e) {
        PlayerData d = plugin.players.get(e.getPlayer());
        if (d != null) {
            d.pendingVelocity = new double[]{e.getVelocity().getX(), e.getVelocity().getY(), e.getVelocity().getZ()};
            d.pendingVelocityTime = System.currentTimeMillis();
            d.exempt("velocity", plugin.config.main().getInt("settings.max-velocity-ticks", 60));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFlight(PlayerToggleFlightEvent e) {
        PlayerData d = plugin.players.get(e.getPlayer());
        if (d != null) d.exempt("flight", plugin.config.main().getInt("settings.flight-cooldown", 80));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onGamemode(PlayerGameModeChangeEvent e) {
        PlayerData d = plugin.players.get(e.getPlayer());
        if (d != null) d.exempt("teleport", 40);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent e) {
        PlayerData d = plugin.players.get(e.getEntity());
        if (d != null) d.exempt("dead", 60);
    }

    @EventHandler
    public void onInvOpen(InventoryOpenEvent e) {
        PlayerData d = plugin.players.get((Player) e.getPlayer());
        if (d != null) d.inventoryOpen = true;
    }
    @EventHandler
    public void onInvClose(InventoryCloseEvent e) {
        PlayerData d = plugin.players.get((Player) e.getPlayer());
        if (d != null) d.inventoryOpen = false;
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK && e.getAction() != Action.LEFT_CLICK_BLOCK) return;
        if (e.getClickedBlock() == null) return;
        PlayerData d = plugin.players.get(e.getPlayer());
        var gh = plugin.checks.byName("GhostHand");
        if (d != null && gh != null && gh.canFlag(d)
                && WorldUtil.losBlocked(e.getPlayer().getWorld(), e.getPlayer().getEyeLocation(),
                        e.getClickedBlock().getLocation().add(0.5, 0.5, 0.5)))
            gh.flag(d, "interact through wall");
    }

    @Override
    public void onPluginMessageReceived(String channel, Player p, byte[] message) {
        if (!channel.equals("minecraft:brand") && !channel.equals("MC|Brand")) return;
        try {
            String brand = ByteStreams.newDataInput(message).readUTF();
            PlayerData d = plugin.players.get(p);
            if (d != null) d.brand = brand;
            plugin.alerts.brand(p, brand);
        } catch (Exception ignored) {}
    }
}
