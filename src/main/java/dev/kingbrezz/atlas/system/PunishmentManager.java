package dev.kingbrezz.atlas.system;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import java.util.*;

public final class PunishmentManager {
    public static final class Cmd{public final double t,i;public final String action;public Cmd(double t,double i,String a){this.t=t;this.i=i;this.action=a;}}
    private static final class Group{int remove=300;List<String> checks=new ArrayList<>();List<Cmd> cmds=new ArrayList<>();
        boolean matches(String n){boolean m=false;for(String c:checks){if(c.startsWith("!")){if(n.equalsIgnoreCase(c.substring(1)))return false;}else if(n.toLowerCase().startsWith(c.toLowerCase()))m=true;}return m;}}
    private final Atlas plugin; private final Map<String,Group> groups=new HashMap<>();
    public PunishmentManager(Atlas p){plugin=p;load();}
    public void load(){groups.clear();ConfigurationSection root=plugin.config.punishments().getConfigurationSection("Punishments");if(root==null)return;
        for(String k:root.getKeys(false)){ConfigurationSection s=root.getConfigurationSection(k);if(s==null)continue;Group g=new Group();g.remove=s.getInt("remove-violations-after",300);g.checks.addAll(s.getStringList("checks"));for(String l:s.getStringList("commands")){Cmd c=parse(l);if(c!=null)g.cmds.add(c);}groups.put(k,g);}}
    public static Cmd parse(String line){if(line==null)return null;int sp=line.indexOf(' ');if(sp<=0)return null;String head=line.substring(0,sp),act=line.substring(sp+1).trim();int c=head.indexOf(':');try{double t=Double.parseDouble(c<0?head:head.substring(0,c));double i=c<0?0:Double.parseDouble(head.substring(c+1));return new Cmd(t,i,act);}catch(NumberFormatException e){return null;}}
    public void onFlag(Check check,PlayerData d,double add,String verbose){
        long now=System.currentTimeMillis();
        for(var e:groups.entrySet()){Group g=e.getValue();if(!g.matches(check.name))continue;
            d.addGroupVl(e.getKey(),add,now,g.remove);double vl=d.groupVl(e.getKey());
            for(Cmd c:g.cmds){if(vl<c.t)continue;boolean fire=c.i<=0?d.once(e.getKey()+":"+c.action):(vl-c.t)%c.i<add;if(fire)execute(check,d,c.action,verbose,false);}}
    }
    public void execute(Check check,PlayerData d,String action,String verbose,boolean broadcast){
        Player p=Bukkit.getPlayer(d.uuid);if(p==null)return;
        Map<String,String> ph=Map.of("player",d.name,"check",check.name,"check_name",check.name,"vl",String.format("%.0f",d.state(check.name).vl),"verbose",verbose==null?"":verbose,"ping",String.valueOf(d.ping),"tps",String.format("%.1f",plugin.tick.tps()),"version",d.version,"brand",d.brand,"server",plugin.config.main().getString("settings.server-name","Atlas"));
        String res=dev.kingbrezz.atlas.lang.LanguageManager.place(action,ph);
        dev.kingbrezz.atlas.api.AtlasAPI.PunishEvent current=new dev.kingbrezz.atlas.api.AtlasAPI.PunishEvent(d,check,res);
        Bukkit.getPluginManager().callEvent(current);if(current.isCancelled())return;
        dev.kingbrezz.atlas.api.AtlasEvents.PunishEvent legacy=new dev.kingbrezz.atlas.api.AtlasEvents.PunishEvent(d,check,res);
        Bukkit.getPluginManager().callEvent(legacy);if(legacy.isCancelled())return;
        long delay=plugin.config.main().getLong("settings.punishment-delay",0);
        Runnable dispatch=()->{
            switch(res){
                case "[alert]"->plugin.alerts.alert(check,d,verbose);
                case "[webhook]"->plugin.discord.punishment(check,d,verbose);
                case "[proxy]"->plugin.proxy.send(check,d,verbose);
                default->{plugin.scheduler.sync(()->Bukkit.dispatchCommand(Bukkit.getConsoleSender(),res));plugin.log.punishment(check,d,res);
                    if(broadcast)plugin.alerts.staff(dev.kingbrezz.atlas.lang.LanguageManager.place(plugin.lang.get("punishment-broadcast",null),ph));}
            }
        };
        if(delay>0)plugin.scheduler.async(()->{try{Thread.sleep(delay);}catch(InterruptedException ignored){Thread.currentThread().interrupt();}dispatch.run();});else dispatch.run();
    }
}
