package dev.kingbrezz.atlas.config;

import dev.kingbrezz.atlas.Atlas;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.util.List;
import java.util.Map;

public final class ConfigManager {
    private final Atlas plugin;
    private FileConfiguration main,checks,punishments,discord,codex;
    public ConfigManager(Atlas p){plugin=p;}
    public void load(){
        plugin.getDataFolder().mkdirs();
        main=load("config.yml");checks=load("checks.yml");migrateLegacyChecks();punishments=load("punishments.yml");discord=load("discord.yml");codex=load("codex.json");
    }
    private FileConfiguration load(String n){File f=new File(plugin.getDataFolder(),n);if(!f.exists()){f.getParentFile().mkdirs();try{plugin.saveResource(n,false);}catch(IllegalArgumentException ignored){}}return YamlConfiguration.loadConfiguration(f);}

    /** One-time migration of the v1.0 inline checks section into the v1.2 checks.yml file. */
    private void migrateLegacyChecks(){
        File marker=new File(plugin.getDataFolder(),"data/config-v1-migrated.yml");
        if(marker.exists())return;
        ConfigurationSection legacy=main.getConfigurationSection("checks");
        if(legacy==null){
            try{marker.getParentFile().mkdirs();java.nio.file.Files.writeString(marker.toPath(),"status: no-legacy-checks\n");}catch(java.io.IOException ignored){}
            return;
        }
        Map<String,String> categories=Map.of("world","player");
        Map<String,String> names=Map.of("fly","flight","simulation","predictive","crash","crasher","spam","packetflood");
        int migrated=0,unmapped=0;
        for(String oldCategory:legacy.getKeys(false)){
            ConfigurationSection oldGroup=legacy.getConfigurationSection(oldCategory);
            if(oldGroup==null)continue;
            String newCategory=categories.getOrDefault(oldCategory.toLowerCase(),oldCategory.toLowerCase());
            for(String oldName:oldGroup.getKeys(false)){
                ConfigurationSection oldCheck=oldGroup.getConfigurationSection(oldName);
                if(oldCheck==null)continue;
                String newName=names.getOrDefault(oldName.toLowerCase(),oldName.toLowerCase());
                String targetCategory=newCategory;
                if(oldCategory.equalsIgnoreCase("player") && (oldName.equalsIgnoreCase("crash") || oldName.equalsIgnoreCase("spam")))targetCategory="exploit";
                ConfigurationSection target=checks.getConfigurationSection("checks."+targetCategory+"."+newName);
                if(target==null){unmapped++;continue;}
                // v1.0 split checks (Aim A/B/C, Killaura A-F, AutoClicker A/B) became
                // one v1.2 check. Avoid arbitrarily overwriting a new default with one sub-check.
                if(oldCheck.getKeys(false).stream().allMatch(k->oldCheck.isConfigurationSection(k))){unmapped++;continue;}
                copyLegacySettings(oldCheck,target);
                migrated++;
            }
        }
        try{
            checks.save(new File(plugin.getDataFolder(),"checks.yml"));
            marker.getParentFile().mkdirs();
            java.nio.file.Files.writeString(marker.toPath(),"status: completed\nmigrated-checks: "+migrated+"\nunmapped-checks: "+unmapped+"\n");
            plugin.getLogger().info("Migrated "+migrated+" legacy check configurations; "+unmapped+" entries need manual review.");
        }catch(java.io.IOException e){plugin.getLogger().warning("Could not save legacy check migration: "+e.getMessage());}
    }
    private void copyLegacySettings(ConfigurationSection source,ConfigurationSection target){
        for(String key:List.of("enabled","punishable","setback","broadcast-punishment","max-violations","alert-interval","dont-alert-until","maximum-ping","minimum-tps","discord-alert-interval","punishment-commands"))
            if(source.contains(key))target.set(key,source.get(key));
        ConfigurationSection buffer=source.getConfigurationSection("buffer");
        if(buffer!=null){
            ConfigurationSection out=target.getConfigurationSection("buffer");
            if(out==null)out=target.createSection("buffer");
            for(String key:List.of("max","multiple","decay"))if(buffer.contains(key))out.set(key,buffer.get(key));
        }
    }

    public FileConfiguration main(){return main;}
    public FileConfiguration checks(){return checks;}
    public FileConfiguration punishments(){return punishments;}
    public FileConfiguration discord(){return discord;}
    public FileConfiguration codex(){return codex;}

    public static final class CheckSettings {
        public boolean enabled=true,punishable=false,setback=false,broadcast=false;
        public double maxVl=20,alertInterval=1,dontAlertUntil=1,maxPing=1500,minTps=17;
        public double bufMax=5,bufMult=0.5,bufDecay=0.5;
        public int discordInterval=5;
        public List<String> punishCommands=List.of();
        public static CheckSettings from(ConfigurationSection s){
            CheckSettings c=new CheckSettings();if(s==null)return c;
            c.enabled=s.getBoolean("enabled",true);c.punishable=s.getBoolean("punishable",false);
            c.setback=s.getBoolean("setback",false);c.broadcast=s.getBoolean("broadcast-punishment",false);
            c.maxVl=s.getDouble("max-violations",20);c.alertInterval=s.getDouble("alert-interval",1);
            c.dontAlertUntil=s.getDouble("dont-alert-until",1);c.maxPing=s.getDouble("maximum-ping",1500);
            c.minTps=s.getDouble("minimum-tps",17);c.discordInterval=s.getInt("discord-alert-interval",5);
            ConfigurationSection b=s.getConfigurationSection("buffer");
            if(b!=null){c.bufMax=b.getDouble("max",5);c.bufMult=b.getDouble("multiple",0.5);c.bufDecay=b.getDouble("decay",0.5);}
            c.punishCommands=s.getStringList("punishment-commands");
            return c;
        }
    }
}
