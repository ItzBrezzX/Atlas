package dev.kingbrezz.atlas.check;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.config.ConfigManager;
import dev.kingbrezz.atlas.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.LinkedHashMap;
import java.util.Map;

public abstract class Check {
    protected final Atlas plugin;
    public final String name,category,description;
    public ConfigManager.CheckSettings cfg=new ConfigManager.CheckSettings();
    private boolean disabled;
    protected Check(Atlas p,String n,String cat,String desc){plugin=p;name=n;category=cat;description=desc;}
    public void reload(){cfg=ConfigManager.CheckSettings.from(plugin.config.checks().getConfigurationSection("checks."+category+"."+name.toLowerCase()));}
    public boolean enabled(){return cfg.enabled&&!disabled;}
    public void disabled(boolean d){disabled=d;}
    public boolean canFlag(PlayerData d){
        if(!enabled()||d==null)return false;
        Player p=Bukkit.getPlayer(d.uuid);if(p==null)return false;
        if(p.hasPermission("atlas.bypass")||p.hasPermission("atlas.bypass."+name.toLowerCase()))return false;
        if(d.ticks<plugin.config.main().getInt("settings.min-ticks-existed",5))return false;
        if(d.exempt("join","teleport","respawn","world","dead"))return false;
        if(d.ping>cfg.maxPing||plugin.tick.tps()<cfg.minTps)return false;
        switch(p.getGameMode()){case CREATIVE:case SPECTATOR:return false;default:}
        if(category.equals("movement")&&(d.exempt("velocity","flight","elytra","vehicle","chunk")||d.gliding||d.flying||p.isInsideVehicle()))return false;
        return true;
    }
    public void flag(PlayerData d,String verbose){flag(d,1,verbose);}
    public void flag(PlayerData d,double add,String verbose){if(canFlag(d))plugin.violations.process(this,d,add,verbose);}
    public boolean buffer(PlayerData d,double add){var s=d.state(name);s.buffer=Math.max(0,s.buffer*cfg.bufMult+add-cfg.bufDecay);return s.buffer>=cfg.bufMax;}
    public void reward(PlayerData d){var s=d.state(name);s.buffer=Math.max(0,s.buffer-cfg.bufDecay);}

    public static final class Registry {
        private final Map<String,Check> map=new LinkedHashMap<>();
        public void add(Check c){map.put(c.name,c);}
        public Check get(String n){return map.get(n);}
        public java.util.Collection<Check> all(){return map.values();}
        public void reload(){map.values().forEach(Check::reload);}
        public int count(){return map.size();}
    }
}
