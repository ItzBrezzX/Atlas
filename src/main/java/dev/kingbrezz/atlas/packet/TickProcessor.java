package dev.kingbrezz.atlas.packet;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.checks.MovementChecks;
import dev.kingbrezz.atlas.checks.WorldChecks;
import dev.kingbrezz.atlas.data.PlayerData;
import dev.kingbrezz.atlas.util.Bounds;
import dev.kingbrezz.atlas.util.WorldUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Tick-thread processing: all world access lives here (Folia region-safe via entity scheduler). */
public final class TickProcessor {
    private final AtlasPlugin plugin;
    private final Map<Player, dev.kingbrezz.atlas.scheduler.Scheduler.Task> tasks = new ConcurrentHashMap<>();

    public TickProcessor(AtlasPlugin plugin) { this.plugin = plugin; }

    public void start(Player p, PlayerData d) {
        tasks.put(p, plugin.scheduler.playerTimer(p, () -> tick(p, d), 1L, 1L));
    }
    public void stop(Player p) {
        var t = tasks.remove(p);
        if (t != null) t.cancel();
    }

    private Check c(String n) { return plugin.checks.byName(n); }

    private void tick(Player p, PlayerData d) {
        if (!p.isOnline()) return;
        d.ticksExisted++;
        World w = p.getWorld();
        // target history snapshot for lag-compensated reach
        for (Entity e : p.getNearbyEntities(6, 6, 6)) {
            if (!(e instanceof LivingEntity)) continue;
            BoundingBox bb = e.getBoundingBox();
            double[] snap = {System.currentTimeMillis(), bb.getMinX(), bb.getMinY(), bb.getMinZ(),
                    bb.getMaxX(), bb.getMaxY(), bb.getMaxZ()};
            Deque<double[]> hist = plugin.receiver.targetHistory.computeIfAbsent(e.getEntityId(), k -> new ArrayDeque<>());
            synchronized (hist) { hist.addLast(snap); while (hist.size() > 40) hist.pollFirst(); }
        }
        // movement
        double[] s;
        while ((s = d.moveQueue.poll()) != null) {
            double x = s[0], y = s[1], z = s[2];
            boolean onGround = s[5] == 1, hasPos = s[7] == 1;
            if (!w.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)) { d.exempt("chunk", 20); continue; }
            boolean ground = WorldUtil.groundAt(w, x, y, z);
            boolean liquid = WorldUtil.liquidAt(w, x, y - 0.1, z);
            boolean climbing = WorldUtil.climbableNear(w, x, y, z);
            Location loc = new Location(w, x, y, z);
            plugin.setbacks.updateSafe(d, loc, ground, liquid, climbing);
            if (hasPos) MovementChecks.process(plugin, d, p, s, ground, liquid, climbing);
            Check gs = c("GroundSpoof");
            if (gs != null && onGround && !ground && !liquid && !climbing && gs.canFlag(d))
                gs.flag(d, "claimed onGround while airborne");
            Check nf = c("NoFall");
            if (nf != null) {
                if (ground) d.fallDistance = 0;
                else if (d.prevDy < 0) d.fallDistance += -d.prevDy;
                if (onGround && d.fallDistance > 2.5 && !ground && nf.canFlag(d))
                    nf.flag(d, String.format("fall=%.2f", d.fallDistance));
            }
        }
        // combat angle / line-of-sight
        long[] atk;
        while ((atk = d.attackQueue.poll()) != null) {
            Entity target = null;
            for (Entity e : p.getNearbyEntities(6, 6, 6)) if (e.getEntityId() == (int) atk[0]) { target = e; break; }
            if (target == null) continue;
            Location eye = p.getEyeLocation();
            Location tc = target.getLocation().add(0, target.getHeight() / 2, 0);
            Check kaE = c("KillauraE"), kaF = c("KillauraF");
            if (kaE != null && kaE.canFlag(d)) {
                double[] dir = Bounds.lookDir(eye.getYaw(), eye.getPitch());
                double tx = tc.getX() - eye.getX(), ty = tc.getY() - eye.getY(), tz = tc.getZ() - eye.getZ();
                double len = Math.sqrt(tx * tx + ty * ty + tz * tz);
                if (len > 0.1) {
                    double dot = (dir[0] * tx + dir[1] * ty + dir[2] * tz) / len;
                    double angle = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dot))));
                    if (angle > 60 && kaE.canFlag(d)) kaE.flag(d, String.format("angle=%.1f°", angle));
                }
            }
            if (kaF != null && WorldUtil.losBlocked(w, eye, tc) && kaF.canFlag(d)) kaF.flag(d, "attack through walls");
        }
        // world
        WorldChecks.process(plugin, d, p, w);
        // frozen
        if (d.frozen) plugin.setbacks.setback(d);
        // elytra state refresh
        d.gliding = p.isGliding();
        if (d.gliding) d.exempt("elytra", 20);
    }
}
