package dev.kingbrezz.atlas;

import dev.kingbrezz.atlas.check.CheckManager;
import dev.kingbrezz.atlas.command.AtlasCommand;
import dev.kingbrezz.atlas.config.ConfigManager;
import dev.kingbrezz.atlas.data.PlayerDataManager;
import dev.kingbrezz.atlas.discord.DiscordWebhook;
import dev.kingbrezz.atlas.engine.*;
import dev.kingbrezz.atlas.history.HistoryStore;
import dev.kingbrezz.atlas.lang.LanguageManager;
import dev.kingbrezz.atlas.listener.ConnectionListener;
import dev.kingbrezz.atlas.packet.PacketReceiver;
import dev.kingbrezz.atlas.packet.TickProcessor;
import dev.kingbrezz.atlas.proxy.ProxyBridge;
import dev.kingbrezz.atlas.scheduler.Scheduler;
import com.github.retrooper.packetevents.PacketEvents;
import io.github.retrooper.packetevents.SpigotPacketEventsBuilder;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class AtlasPlugin extends JavaPlugin {
    private static AtlasPlugin instance;
    public ConfigManager config;
    public LanguageManager lang;
    public Scheduler scheduler;
    public PlayerDataManager players;
    public CheckManager checks;
    public ViolationManager violations;
    public PunishmentEngine punishments;
    public AlertManager alerts;
    public SetbackManager setbacks;
    public TpsTracker tps;
    public HistoryStore history;
    public DiscordWebhook discord;
    public ProxyBridge proxy;
    public PacketReceiver receiver;
    public TickProcessor tick;
    private Metrics metrics;

    public static AtlasPlugin get() { return instance; }

    @Override
    public void onLoad() {
        instance = this;
        config = new ConfigManager(this);
        config.load();
        PacketEvents.setAPI(SpigotPacketEventsBuilder.build(this));
        PacketEvents.getAPI().getSettings().checkForUpdates(false).reEncode(false);
        PacketEvents.getAPI().load();
    }

    @Override
    public void onEnable() {
        scheduler = Scheduler.create(this);
        lang = new LanguageManager(this);
        players = new PlayerDataManager(this);
        tps = new TpsTracker(this);
        checks = new CheckManager(this);
        violations = new ViolationManager(this);
        punishments = new PunishmentEngine(this);
        alerts = new AlertManager(this);
        setbacks = new SetbackManager(this);
        history = new HistoryStore(this);
        discord = new DiscordWebhook(this);
        proxy = new ProxyBridge(this);
        receiver = new PacketReceiver(this);
        tick = new TickProcessor(this);
        PacketEvents.getAPI().init();
        PacketEvents.getAPI().getEventManager().registerListener(receiver);
        Bukkit.getPluginManager().registerEvents(new ConnectionListener(this), this);
        AtlasCommand cmd = new AtlasCommand(this);
        getCommand("atlas").setExecutor(cmd);
        getCommand("atlas").setTabCompleter(cmd);
        getCommand("alerts").setExecutor(cmd);
        getCommand("verbose").setExecutor(cmd);
        for (Player p : Bukkit.getOnlinePlayers()) players.join(p);
        tps.start();
        violations.startDecay();
        receiver.startConnectionWatchdog();
        if (config.main().getBoolean("settings.bstats", true)) {
            metrics = new Metrics(this, 24000);
            metrics.addCustomChart(new org.bstats.charts.SimplePie("platform",
                    () -> scheduler.isFolia() ? "folia" : Bukkit.getName()));
        }
        getLogger().info("Atlas v" + getDescription().getVersion() + " enabled — "
                + checks.count() + " checks, " + lang.count() + " languages, platform="
                + (scheduler.isFolia() ? "Folia" : "Bukkit/Paper/Spigot/Purpur"));
    }

    @Override
    public void onDisable() {
        if (scheduler != null) scheduler.cancelAll();
        if (PacketEvents.getAPI() != null) PacketEvents.getAPI().terminate();
        if (history != null) history.close();
        instance = null;
    }
}
