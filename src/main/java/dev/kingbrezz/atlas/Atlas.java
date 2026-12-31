package dev.kingbrezz.atlas;

import dev.kingbrezz.atlas.api.AtlasAPI;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.checks.*;
import dev.kingbrezz.atlas.command.AtlasCommand;
import dev.kingbrezz.atlas.config.ConfigManager;
import dev.kingbrezz.atlas.data.PlayerData;
import dev.kingbrezz.atlas.engine.TickEngine;
import dev.kingbrezz.atlas.lang.LanguageManager;
import dev.kingbrezz.atlas.listener.*;
import dev.kingbrezz.atlas.packet.NettyInjector;
import dev.kingbrezz.atlas.scheduler.Scheduler;
import dev.kingbrezz.atlas.system.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class Atlas extends JavaPlugin {
    private static Atlas instance;
    public ConfigManager config; public LanguageManager lang; public Scheduler scheduler;
    public final Players players=new Players(); public Check.Registry registry=new Check.Registry();
    public TickEngine tick; public PunishmentManager punishments; public AlertManager alerts;
    public Intervention intervention; public LogManager log; public DiscordWebhook discord;
    public ProxyBridge proxy; public Codex codex; public NettyInjector netty;
    public final Violations violations=new Violations();
    public static Atlas get(){return instance;}

    public final class Players {
        private final Map<UUID,PlayerData> map=new ConcurrentHashMap<>();
        public PlayerData join(Player p){PlayerData d=new PlayerData(p);d.alerts=config.main().getBoolean("settings.toggle-alerts-on-join",true)&&p.hasPermission("atlas.alerts");d.exempt("join",config.main().getInt("settings.join-check-wait-ticks",60));map.put(p.getUniqueId(),d);tick.startPlayer(p,d);return d;}
        public void quit(Player p){map.remove(p.getUniqueId());tick.stopPlayer(p);}
        public PlayerData get(Player p){return p==null?null:map.get(p.getUniqueId());}
        public PlayerData get(UUID id){return map.get(id);}
        public Map<UUID,PlayerData> all(){return map;}
    }
    public final class Violations {
        public void process(Check c,PlayerData d,double add,String v){
            long now=System.currentTimeMillis();
            if(config.main().getBoolean("settings.enable-api",false)){
                AtlasAPI.FlagEvent current=new AtlasAPI.FlagEvent(d,c,d.state(c.name).vl+add,v);
                Bukkit.getPluginManager().callEvent(current);if(current.isCancelled())return;
                dev.kingbrezz.atlas.api.AtlasEvents.FlagEvent legacy=new dev.kingbrezz.atlas.api.AtlasEvents.FlagEvent(d,c,d.state(c.name).vl+add,v);
                Bukkit.getPluginManager().callEvent(legacy);if(legacy.isCancelled())return;
            }
            var s=d.state(c.name);s.flag(add);
            punishments.onFlag(c,d,add,v);
            if(c.cfg.punishable&&s.vl>=c.cfg.maxVl&&!s.punished){s.punished=true;for(String cmd:c.cfg.punishCommands)punishments.execute(c,d,cmd,v,c.cfg.broadcast);}
            if(s.vl>=c.cfg.dontAlertUntil&&s.vl-s.lastAlertVl>=c.cfg.alertInterval){s.lastAlertVl=s.vl;alerts.alert(c,d,v);}
            alerts.verbose(c,d,v);
            if(c.cfg.discordInterval>0&&s.flags%c.cfg.discordInterval==0)discord.alert(c,d,v);
            if(c.cfg.setback&&c.category.equals("movement"))intervention.setback(d);
            log.flag(c,d,v);
        }
    }

    @Override public void onEnable(){
        instance=this;
        config=new ConfigManager(this);config.load();
        scheduler=Scheduler.create(this);
        lang=new LanguageManager(this);
        tick=new TickEngine(this);
        punishments=new PunishmentManager(this);
        alerts=new AlertManager(this);
        intervention=new Intervention(this);
        log=new LogManager(this);
        discord=new DiscordWebhook(this);
        proxy=new ProxyBridge(this);
        codex=new Codex(this);
        netty=new NettyInjector(this);
        MovementChecks.register(this,registry);CombatChecks.register(this,registry);
        PlayerChecks.register(this,registry);ExploitChecks.register(this,registry);UpgradeChecks.register(this,registry);
        registry.reload();
        Bukkit.getPluginManager().registerEvents(new MovementListener(this),this);
        Bukkit.getPluginManager().registerEvents(new CombatListener(this),this);
        Bukkit.getPluginManager().registerEvents(new ConnectionListener(this),this);
        Bukkit.getPluginManager().registerEvents(new PlayerStateListener(this),this);
        Bukkit.getPluginManager().registerEvents(new FreezeListener(this),this);
        Bukkit.getPluginManager().registerEvents(new dev.kingbrezz.atlas.listener.ExploitListener(this),this);
        AtlasCommand cmd=new AtlasCommand(this);
        getCommand("atlas").setExecutor(cmd);getCommand("atlas").setTabCompleter(cmd);
        getCommand("alerts").setExecutor(cmd);getCommand("verbose").setExecutor(cmd);
        for(Player p:Bukkit.getOnlinePlayers())players.join(p);
        tick.start();
        if(config.main().getBoolean("settings.bstats",true)){
            org.bstats.bukkit.Metrics metrics=new org.bstats.bukkit.Metrics(this,24000);
            metrics.addCustomChart(new org.bstats.charts.SimplePie("platform",()->scheduler.isFolia()?"folia":Bukkit.getName()));
        }
        getLogger().info("Atlas v"+getDescription().getVersion()+" — "+registry.count()+" checks, "+lang.count()+" langs, platform="+dev.kingbrezz.atlas.util.Util.ServerPlatform.name());
    }
    @Override public void onDisable(){
        if(netty!=null)for(Player p:Bukkit.getOnlinePlayers())netty.uninject(p);
        if(scheduler!=null)scheduler.cancelAll();
        if(log!=null)log.close();
        instance=null;
    }
}
