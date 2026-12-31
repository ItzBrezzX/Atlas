package dev.kingbrezz.atlas.proxy;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import dev.kingbrezz.atlas.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.nio.charset.StandardCharsets;

public final class ProxyBridge implements PluginMessageListener {
    private final AtlasPlugin plugin;
    public ProxyBridge(AtlasPlugin plugin) {
        this.plugin = plugin;
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, "BungeeCord");
        plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, "atlas:alerts", this);
    }

    public void send(Check c, PlayerData d, String verbose) {
        if (!plugin.config.main().getBoolean("alerts.proxy.send", false)) return;
        Player p = Bukkit.getPlayer(d.uuid);
        if (p == null) return;
        String msg = Text.color("&8[&cAtlas&8] &e" + d.name + " &7failed &e" + c.name + " &8[&e"
                + String.format("%.0f", d.state(c.name).vl) + "vl&8] &7" + (verbose == null ? "" : verbose));
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("Forward"); out.writeUTF("ALL"); out.writeUTF("atlas:alerts");
        byte[] data = msg.getBytes(StandardCharsets.UTF_8);
        out.writeShort(data.length); out.write(data);
        p.sendPluginMessage(plugin, "BungeeCord", out.toByteArray());
    }

    @Override
    public void onPluginMessageReceived(String channel, Player p, byte[] message) {
        if (!channel.equals("atlas:alerts") || !plugin.config.main().getBoolean("alerts.proxy.receive", false)) return;
        String msg = new String(message, StandardCharsets.UTF_8);
        for (Player o : Bukkit.getOnlinePlayers())
            if (o.hasPermission("atlas.alerts")) o.sendMessage(msg);
    }
}
