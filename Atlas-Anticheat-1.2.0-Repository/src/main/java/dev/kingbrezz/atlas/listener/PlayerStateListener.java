package dev.kingbrezz.atlas.listener;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.*;

public final class PlayerStateListener implements Listener {
    private final Atlas plugin; public PlayerStateListener(Atlas p){plugin=p;}
    private PlayerData d(Player p){return plugin.players.get(p);}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void teleport(PlayerTeleportEvent e){PlayerData x=d(e.getPlayer());if(x!=null){x.exempt("teleport",40);x.safe=null;x.pendingVel=null;}}
    @EventHandler(priority=EventPriority.MONITOR)
    public void respawn(PlayerRespawnEvent e){PlayerData x=d(e.getPlayer());if(x!=null){x.exempt("respawn",40);x.safe=null;}}
    @EventHandler(priority=EventPriority.MONITOR)
    public void world(PlayerChangedWorldEvent e){PlayerData x=d(e.getPlayer());if(x!=null){x.exempt("world",60);x.safe=null;}}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void flight(PlayerToggleFlightEvent e){PlayerData x=d(e.getPlayer());if(x!=null)x.exempt("flight",plugin.config.main().getInt("settings.flight-cooldown",80));}
    @EventHandler(priority=EventPriority.MONITOR)
    public void gamemode(PlayerGameModeChangeEvent e){PlayerData x=d(e.getPlayer());if(x!=null)x.exempt("teleport",40);}
    @EventHandler(priority=EventPriority.MONITOR)
    public void death(org.bukkit.event.entity.PlayerDeathEvent e){PlayerData x=d(e.getEntity());if(x!=null)x.exempt("dead",60);}
    @EventHandler public void invOpen(InventoryOpenEvent e){PlayerData x=d((Player)e.getPlayer());if(x!=null)x.inventoryOpen=true;}
    @EventHandler public void invClose(InventoryCloseEvent e){PlayerData x=d((Player)e.getPlayer());if(x!=null)x.inventoryOpen=false;}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void place(BlockPlaceEvent e){PlayerData x=d(e.getPlayer());if(x==null)return;var b=e.getBlockPlaced();
        x.placeQueue.add(new double[]{b.getX(),b.getY(),b.getZ(),System.currentTimeMillis(),e.getPlayer().getLocation().getYaw(),e.getPlayer().getLocation().getPitch()});}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void dig(org.bukkit.event.block.BlockBreakEvent e){PlayerData x=d(e.getPlayer());if(x==null)return;var b=e.getBlock();
        x.digQueue.add(new double[]{b.getX(),b.getY(),b.getZ(),2,System.currentTimeMillis()});}
    @EventHandler(priority=EventPriority.MONITOR)
    public void interact(PlayerInteractEvent e){PlayerData x=d(e.getPlayer());if(x==null)return;
        if(e.getAction()==org.bukkit.event.block.Action.RIGHT_CLICK_AIR||e.getAction()==org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK)x.usingItem=true;}
    @EventHandler(priority=EventPriority.MONITOR)
    public void sprint(PlayerToggleSprintEvent e){PlayerData x=d(e.getPlayer());if(x!=null)x.sprinting=e.isSprinting();}
    @EventHandler(priority=EventPriority.MONITOR)
    public void sneak(PlayerToggleSneakEvent e){PlayerData x=d(e.getPlayer());if(x!=null)x.sneaking=e.isSneaking();}
}
