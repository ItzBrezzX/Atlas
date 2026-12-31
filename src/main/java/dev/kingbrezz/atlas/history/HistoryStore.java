package dev.kingbrezz.atlas.history;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import dev.kingbrezz.atlas.util.Text;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class HistoryStore {
    private final AtlasPlugin plugin;
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Atlas-History"); t.setDaemon(true); return t;
    });
    private Connection conn;
    private boolean enabled;

    public HistoryStore(AtlasPlugin plugin) {
        this.plugin = plugin;
        enabled = plugin.config.main().getBoolean("history.enabled", true);
        if (!enabled) return;
        io.submit(() -> {
            try {
                String type = plugin.config.main().getString("history.database.type", "H2").toUpperCase();
                if (type.equals("MYSQL")) {
                    String host = plugin.config.main().getString("history.database.host", "localhost");
                    int port = plugin.config.main().getInt("history.database.port", 3306);
                    String db = plugin.config.main().getString("history.database.database", "atlas");
                    conn = DriverManager.getConnection("jdbc:mysql://" + host + ":" + port + "/" + db
                            + "?useSSL=false&allowPublicKeyRetrieval=true",
                            plugin.config.main().getString("history.database.username", "root"),
                            plugin.config.main().getString("history.database.password", ""));
                } else {
                    File dir = new File(plugin.getDataFolder(), "data"); dir.mkdirs();
                    conn = DriverManager.getConnection("jdbc:h2:file:" + new File(dir, "history").getAbsolutePath()
                            + ";AUTO_SERVER=FALSE");
                }
                try (Statement st = conn.createStatement()) {
                    st.execute("CREATE TABLE IF NOT EXISTS atlas_flags (id BIGINT AUTO_INCREMENT PRIMARY KEY, ts BIGINT, uuid VARCHAR(36), name VARCHAR(32), check_name VARCHAR(32), category VARCHAR(16), vl DOUBLE, verbose VARCHAR(255), ping BIGINT, tps DOUBLE, version VARCHAR(32), brand VARCHAR(128), server VARCHAR(64))");
                    st.execute("CREATE TABLE IF NOT EXISTS atlas_punishments (id BIGINT AUTO_INCREMENT PRIMARY KEY, ts BIGINT, uuid VARCHAR(36), name VARCHAR(32), check_name VARCHAR(32), command VARCHAR(255), vl DOUBLE)");
                }
            } catch (SQLException e) {
                plugin.getLogger().warning("History database unavailable: " + e.getMessage());
                enabled = false;
            }
        });
    }

    public void flag(Check c, PlayerData d, String verbose) {
        if (!enabled) return;
        double vl = d.state(c.name).vl; long ping = d.ping; double tps = plugin.tps.tps();
        String v = verbose == null ? "" : verbose;
        io.submit(() -> {
            if (conn == null) return;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO atlas_flags (ts,uuid,name,check_name,category,vl,verbose,ping,tps,version,brand,server) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)")) {
                ps.setLong(1, System.currentTimeMillis()); ps.setString(2, d.uuid.toString()); ps.setString(3, d.name);
                ps.setString(4, c.name); ps.setString(5, c.category); ps.setDouble(6, vl);
                ps.setString(7, v.length() > 255 ? v.substring(0, 255) : v);
                ps.setLong(8, ping); ps.setDouble(9, tps); ps.setString(10, d.clientVersion);
                ps.setString(11, d.brand); ps.setString(12, plugin.config.main().getString("settings.server-name", "Atlas"));
                ps.executeUpdate();
            } catch (SQLException ignored) {}
        });
    }

    public void punishment(Check c, PlayerData d, String command) {
        if (!enabled) return;
        io.submit(() -> {
            if (conn == null) return;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO atlas_punishments (ts,uuid,name,check_name,command,vl) VALUES (?,?,?,?,?,?)")) {
                ps.setLong(1, System.currentTimeMillis()); ps.setString(2, d.uuid.toString()); ps.setString(3, d.name);
                ps.setString(4, c.name); ps.setString(5, command.length() > 255 ? command.substring(0, 255) : command);
                ps.setDouble(6, d.state(c.name).vl); ps.executeUpdate();
            } catch (SQLException ignored) {}
        });
    }

    public void logs(String name, int page, Consumer<List<String>> out) {
        if (!enabled) { out.accept(List.of()); return; }
        int perPage = plugin.config.main().getInt("history.entries-per-page", 15);
        io.submit(() -> {
            List<String> lines = new ArrayList<>();
            if (conn == null) { out.accept(lines); return; }
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT ts,check_name,vl,verbose FROM atlas_flags WHERE LOWER(name)=LOWER(?) ORDER BY ts DESC LIMIT ? OFFSET ?")) {
                ps.setString(1, name); ps.setInt(2, perPage); ps.setInt(3, (page - 1) * perPage);
                ResultSet rs = ps.executeQuery();
                while (rs.next())
                    lines.add(Text.color("&8[&7" + new java.text.SimpleDateFormat("MM-dd HH:mm").format(new java.util.Date(rs.getLong(1)))
                            + "&8] &e" + rs.getString(2) + " &7vl:&e" + String.format("%.0f", rs.getDouble(3))
                            + " &8" + rs.getString(4)));
            } catch (SQLException ignored) {}
            plugin.scheduler.sync(() -> out.accept(lines));
        });
    }

    public void top(Consumer<List<String>> out) {
        if (!enabled) { out.accept(List.of()); return; }
        io.submit(() -> {
            List<String> lines = new ArrayList<>();
            if (conn == null) { out.accept(lines); return; }
            try (Statement st = conn.createStatement()) {
                ResultSet rs = st.executeQuery("SELECT name, SUM(vl) AS total FROM atlas_flags GROUP BY name ORDER BY total DESC LIMIT 10");
                int i = 1;
                while (rs.next())
                    lines.add(Text.color("&8" + (i++) + ". &e" + rs.getString(1) + " &7total vl: &e" + String.format("%.0f", rs.getDouble(2))));
            } catch (SQLException ignored) {}
            plugin.scheduler.sync(() -> out.accept(lines));
        });
    }

    public void close() {
        io.submit(() -> { try { if (conn != null) conn.close(); } catch (SQLException ignored) {} });
        io.shutdown();
    }
}
