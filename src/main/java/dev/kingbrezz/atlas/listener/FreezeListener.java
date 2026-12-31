package dev.kingbrezz.atlas.listener;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.data.PlayerData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class FreezeListener implements Listener {
    private final Atlas plugin; public FreezeListener(Atlas p){plugin=p;}
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void move(PlayerMoveEvent e){
        PlayerData d=plugin.players.get(e.getPlayer());
        if(d!=null&&d.frozen&&e.getFrom().distanceSquared(e.getTo())>0.0001){e.setCancelled(true);}
    }
    @EventHandler public void quit(PlayerQuitEvent e){
        PlayerData d=plugin.players.get(e.getPlayer());
        if(d!=null&&d.frozen)plugin.alerts.staff("&e"+d.name+" &7logged out while frozen.");
    }
}
