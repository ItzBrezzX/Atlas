package dev.kingbrezz.atlas.system;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import java.util.LinkedHashSet;
import java.util.Set;

public final class Intervention {
    private final Atlas plugin; private final Set<String> jday=new LinkedHashSet<>();
    public Intervention(Atlas p){plugin=p;}
    public void setback(PlayerData d){
        Player p=Bukkit.getPlayer(d.uuid);if(p==null||d.safe==null)return;
        if(plugin.config.main().getBoolean("settings.dont-setback-lower-positions",false)&&d.safe.getY()<p.getLocation().getY()-1)return;
        Location to=d.safe.clone();to.setYaw(p.getLocation().getYaw());to.setPitch(p.getLocation().getPitch());
        d.exempt("teleport",40);plugin.scheduler.player(p,()->p.teleport(to));
    }
    public void freeze(PlayerData d,boolean on){d.frozen=on;}
    public void knockback(Player p){plugin.scheduler.player(p,()->p.setVelocity(new org.bukkit.util.Vector((Math.random()-0.5)*2,0.5,(Math.random()-0.5)*2)));}
    public void rotate(Player p){plugin.scheduler.player(p,()->{Location l=p.getLocation();l.setYaw((float)(Math.random()*360));p.teleport(l);});}
    public void shuffle(Player p){plugin.scheduler.player(p,()->{var inv=p.getInventory();for(int i=0;i<9;i++){int j=(int)(Math.random()*9);var a=inv.getItem(i);var b=inv.getItem(j);inv.setItem(i,b);inv.setItem(j,a);}});}
    public void jdayAdd(String n){jday.add(n);}
    public void jdayRemove(String n){jday.remove(n);}
    public Set<String> jdayList(){return jday;}
    public void jdayExecute(){
        for(String n:new java.util.ArrayList<>(jday)){
            Player p=Bukkit.getPlayerExact(n);if(p==null)continue;
            PlayerData d=plugin.players.get(p);if(d==null)continue;
            Check c=plugin.registry.get("Reach");
            for(String cmd:plugin.config.main().getStringList("commands.ban.commands"))
                plugin.punishments.execute(c,d,cmd,"jday",true);
            jday.remove(n);
        }
    }
}
