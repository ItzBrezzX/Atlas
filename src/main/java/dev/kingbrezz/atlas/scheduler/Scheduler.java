package dev.kingbrezz.atlas.scheduler;

import dev.kingbrezz.atlas.AtlasPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Unified scheduler: Bukkit/Paper/Spigot/Purpur + Folia (region-aware, via reflection). */
public abstract class Scheduler {
    protected final List<Task> tasks = new CopyOnWriteArrayList<>();
    public abstract boolean isFolia();
    public abstract void sync(Runnable r);
    public abstract void async(Runnable r);
    public abstract void player(Player p, Runnable r);
    public abstract Task timer(Runnable r, long delayTicks, long periodTicks);
    public abstract Task playerTimer(Player p, Runnable r, long delayTicks, long periodTicks);
    public void cancelAll() { tasks.forEach(Task::cancel); tasks.clear(); }
    protected Task track(Task t) { tasks.add(t); return t; }

    public interface Task { void cancel(); }

    public static Scheduler create(AtlasPlugin plugin) {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return new Folia(plugin);
        } catch (ClassNotFoundException e) {
            return new BukkitScheduler(plugin);
        }
    }

    static final class BukkitScheduler extends Scheduler {
        private final Plugin plugin;
        BukkitScheduler(Plugin p) { plugin = p; }
        public boolean isFolia() { return false; }
        public void sync(Runnable r) { Bukkit.getScheduler().runTask(plugin, r); }
        public void async(Runnable r) { Bukkit.getScheduler().runTaskAsynchronously(plugin, r); }
        public void player(Player p, Runnable r) { sync(r); }
        public Task timer(Runnable r, long d, long per) {
            return track(() -> Bukkit.getScheduler().runTaskTimer(plugin, r, d, per).cancel());
        }
        public Task playerTimer(Player p, Runnable r, long d, long per) { return timer(r, d, per); }
    }

    static final class Folia extends Scheduler {
        private final Plugin plugin;
        private final Object global, async;
        private final Method gRun, gTimer, aRun, aTimer, eRun, eTimer, tCancel;
        @SuppressWarnings("unchecked")
        Folia(Plugin p) {
            plugin = p;
            try {
                Object server = Bukkit.getServer();
                global = server.getClass().getMethod("getGlobalRegionScheduler").invoke(server);
                async = server.getClass().getMethod("getAsyncScheduler").invoke(server);
                Class<?> st = Class.forName("io.papermc.paper.threadedregions.scheduler.ScheduledTask");
                gRun = global.getClass().getMethod("run", Plugin.class, Consumer.class);
                gTimer = global.getClass().getMethod("runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class);
                aRun = async.getClass().getMethod("runNow", Plugin.class, Consumer.class);
                aTimer = async.getClass().getMethod("runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class, TimeUnit.class);
                eRun = Player.class.getMethod("getScheduler").getReturnType()
                        .getMethod("run", Plugin.class, Consumer.class, Runnable.class);
                eTimer = Player.class.getMethod("getScheduler").getReturnType()
                        .getMethod("runAtFixedRate", Plugin.class, Consumer.class, Runnable.class, long.class, long.class);
                tCancel = st.getMethod("cancel");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Folia scheduler bridge failed", e);
            }
        }
        public boolean isFolia() { return true; }
        private Consumer<Object> wrap(Runnable r) { return t -> r.run(); }
        private Task task(Object scheduled) {
            return track(() -> { try { tCancel.invoke(scheduled); } catch (ReflectiveOperationException ignored) {} });
        }
        public void sync(Runnable r) { try { gRun.invoke(global, plugin, wrap(r)); } catch (ReflectiveOperationException e) { r.run(); } }
        public void async(Runnable r) { try { aRun.invoke(async, plugin, wrap(r)); } catch (ReflectiveOperationException e) { r.run(); } }
        public void player(Player p, Runnable r) {
            try {
                Object es = p.getClass().getMethod("getScheduler").invoke(p);
                eRun.invoke(es, plugin, wrap(r), (Runnable) () -> {});
            } catch (ReflectiveOperationException e) { sync(r); }
        }
        public Task timer(Runnable r, long d, long per) {
            try { return task(gTimer.invoke(global, plugin, wrap(r), Math.max(1, d), Math.max(1, per))); }
            catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
        public Task playerTimer(Player p, Runnable r, long d, long per) {
            try {
                Object es = p.getClass().getMethod("getScheduler").invoke(p);
                return task(eTimer.invoke(es, plugin, wrap(r), (Runnable) () -> {}, Math.max(1, d), Math.max(1, per)));
            } catch (ReflectiveOperationException e) { return timer(r, d, per); }
        }
    }
}
