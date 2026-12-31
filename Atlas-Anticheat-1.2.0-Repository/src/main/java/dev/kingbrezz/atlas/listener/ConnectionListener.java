package dev.kingbrezz.atlas.listener;

import com.google.common.io.ByteStreams;
import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.messaging.PluginMessageListener;

public final class ConnectionListener implements Listener, PluginMessageListener {
    private final Atlas plugin;
    public ConnectionListener(Atlas p){plugin=p;
        p.getServer().getMessenger().registerIncomingPluginChannel(p,"minecraft:brand",this);
        p.getServer().getMessenger().registerIncomingPluginChannel(p,"MC|Brand",this);}
    @EventHandler(priority=EventPriority.MONITOR)
    public void join(PlayerJoinEvent e){
        PlayerData d=plugin.players.join(e.getPlayer());
        plugin.netty.inject(e.getPlayer());
        plugin.scheduler.player(e.getPlayer(),()->{});
    }
    @EventHandler(priority=EventPriority.MONITOR)
    public void quit(PlayerQuitEvent e){plugin.netty.uninject(e.getPlayer());plugin.players.quit(e.getPlayer());}
    @Override public void onPluginMessageReceived(String ch,Player p,byte[] msg){
        if(!ch.equals("minecraft:brand")&&!ch.equals("MC|Brand"))return;
        try{String brand=ByteStreams.newDataInput(msg).readUTF();PlayerData d=plugin.players.get(p);if(d!=null)d.brand=brand;
            plugin.codex.signature(p,brand);plugin.alerts.brand(p,brand);}catch(Exception ignored){}
    }
}
