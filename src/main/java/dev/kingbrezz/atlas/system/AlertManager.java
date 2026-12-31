package dev.kingbrezz.atlas.system;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import dev.kingbrezz.atlas.lang.LanguageManager;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AlertManager {
    private final Atlas plugin; public AlertManager(Atlas p){plugin=p;}
    private Map<String,String> ph(Check c,PlayerData d,String v){
        Map<String,String> m=new HashMap<>();
        m.put("player",d.name);m.put("check",c.name);m.put("check_name",c.name);m.put("type",c.name.replaceAll("^[A-Za-z]+",""));
        m.put("vl",String.format("%.0f",d.state(c.name).vl));m.put("max-vl",String.format("%.0f",c.cfg.maxVl));
        m.put("verbose",v==null?"":v);m.put("description",c.description);m.put("ping",String.valueOf(d.ping));
        m.put("tps",String.format("%.1f",plugin.tick.tps()));m.put("version",d.version);m.put("brand",d.brand);m.put("client-brand",d.brand);
        m.put("prefix",plugin.lang.legacy(plugin.lang.get("prefix",Bukkit.getPlayer(d.uuid))));
        return m;
    }
    public void alert(Check c,PlayerData d,String v){
        Map<String,String> ph=ph(c,d,v);
        String line=plugin.lang.legacy(LanguageManager.place(plugin.lang.get("alert-format",Bukkit.getPlayer(d.uuid)),ph));
        List<String> hover=plugin.lang.list("alert-hover",Bukkit.getPlayer(d.uuid)).stream().map(s->plugin.lang.legacy(LanguageManager.place(s,ph))).collect(java.util.stream.Collectors.toList());
        BaseComponent[] comp=TextComponent.fromLegacyText(line);
        HoverEvent he=new HoverEvent(HoverEvent.Action.SHOW_TEXT,new Text(String.join("\n",hover)));
        ClickEvent ce=new ClickEvent(ClickEvent.Action.RUN_COMMAND,"/tp "+d.name);
        for(BaseComponent b:comp){b.setHoverEvent(he);b.setClickEvent(ce);}
        for(Player o:Bukkit.getOnlinePlayers()){PlayerData od=plugin.players.get(o);if(o.hasPermission("atlas.alerts")&&od!=null&&od.alerts)o.spigot().sendMessage(comp);}
        if(plugin.config.main().getBoolean("alerts.print-to-console",true))Bukkit.getConsoleSender().sendMessage(net.md_5.bungee.api.ChatColor.stripColor(line));
        if(plugin.config.main().getBoolean("alerts.proxy.send",false))plugin.proxy.send(c,d,v);
    }
    public void verbose(Check c,PlayerData d,String v){
        Map<String,String> ph=ph(c,d,v);
        String line=plugin.lang.legacy(LanguageManager.place(plugin.lang.get("verbose-format",Bukkit.getPlayer(d.uuid)),ph));
        for(Player o:Bukkit.getOnlinePlayers()){PlayerData od=plugin.players.get(o);if(o.hasPermission("atlas.verbose")&&od!=null&&od.verbose)o.sendMessage(line);}
        if(plugin.config.main().getBoolean("verbose.print-to-console",false))Bukkit.getConsoleSender().sendMessage(net.md_5.bungee.api.ChatColor.stripColor(line));
    }
    public void staff(String msg){String l=plugin.lang.legacy(msg);for(Player o:Bukkit.getOnlinePlayers())if(o.hasPermission("atlas.alerts"))o.sendMessage(l);}
    public void brand(Player p,String brand){
        if(!plugin.config.main().getBoolean("client-brand.enabled",true))return;
        for(String rx:plugin.config.main().getStringList("client-brand.ignored-clients"))if(brand.matches(rx))return;
        String msg=plugin.lang.legacy(LanguageManager.place(plugin.lang.get("brand-format",p),Map.of("player",p.getName(),"brand",brand)));
        for(Player o:Bukkit.getOnlinePlayers())if(o.hasPermission("atlas.alerts"))o.sendMessage(msg);
    }
}
