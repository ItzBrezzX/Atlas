package dev.kingbrezz.atlas.system;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;
import java.nio.charset.StandardCharsets;

public final class ProxyBridge implements PluginMessageListener {
    private final Atlas plugin;
    public ProxyBridge(Atlas p){plugin=p;p.getServer().getMessenger().registerOutgoingPluginChannel(p,"BungeeCord");p.getServer().getMessenger().registerIncomingPluginChannel(p,"atlas:alerts",this);}
    public void send(Check c,PlayerData d,String v){
        if(!plugin.config.main().getBoolean("alerts.proxy.send",false))return;
        Player p=Bukkit.getPlayer(d.uuid);if(p==null)return;
        String msg="&8[&cAtlas&8] &e"+d.name+" &7failed &e"+c.name+" &8[&e"+String.format("%.0f",d.state(c.name).vl)+"vl&8] &7"+(v==null?"":v);
        ByteArrayDataOutput out=ByteStreams.newDataOutput();out.writeUTF("Forward");out.writeUTF("ALL");out.writeUTF("atlas:alerts");
        byte[] data=msg.getBytes(StandardCharsets.UTF_8);out.writeShort(data.length);out.write(data);
        p.sendPluginMessage(plugin,"BungeeCord",out.toByteArray());
    }
    @Override public void onPluginMessageReceived(String ch,Player p,byte[] msg){
        if(!ch.equals("atlas:alerts")||!plugin.config.main().getBoolean("alerts.proxy.receive",false))return;
        String s=new String(msg,StandardCharsets.UTF_8);
        for(Player o:Bukkit.getOnlinePlayers())if(o.hasPermission("atlas.alerts"))o.sendMessage(dev.kingbrezz.atlas.lang.LanguageManager.legacy(s));
    }
}
