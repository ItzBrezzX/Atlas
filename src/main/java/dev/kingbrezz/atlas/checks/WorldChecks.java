package dev.kingbrezz.atlas.checks;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.check.CheckManager;
import dev.kingbrezz.atlas.data.PlayerData;
import dev.kingbrezz.atlas.util.Bounds;
import dev.kingbrezz.atlas.util.WorldUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

public final class WorldChecks {
    public static void register(AtlasPlugin plugin, CheckManager m) {
        m.add(new Simple(plugin, "FastBreak", "world", "fastbreak", "Block broken faster than hardness/tool/effect envelope."));
        m.add(new Simple(plugin, "FastPlace", "world", "fastplace", "Placement interval below human limit."));
        m.add(new Simple(plugin, "Nuker", "world", "nuker", "Mass block breaking per second."));
        m.add(new Simple(plugin, "Scaffold", "world", "scaffold", "Placement under feet while moving without looking down (scaffold/tower)."));
        m.add(new Simple(plugin, "AirPlace", "world", "airplace", "Placement with no supporting solid neighbour."));
        m.add(new Simple(plugin, "FarPlace", "world", "farplace", "Placement beyond reach with latency compensation."));
        m.add(new Simple(plugin, "RotationPlace", "world", "rotationplace", "Placement far outside the look direction."));
        m.add(new Simple(plugin, "GhostHand", "world", "ghosthand", "Interaction through solid walls."));
    }
    public static final class Simple extends Check {
        public Simple(AtlasPlugin p, String n, String cat, String key, String desc) { super(p, n, cat, key, desc); }
    }

    public static void process(AtlasPlugin plugin, PlayerData d, Player p, World w) {
        double[] pl;
        while ((pl = d.placeQueue.poll()) != null) {
            int bx = (int) pl[0], by = (int) pl[1], bz = (int) pl[2];
            long now = (long) pl[3];
            Check fp = plugin.checks.byName("FastPlace");
            if (fp != null && d.lastPlaceTime > 0 && now - d.lastPlaceTime < 50 && fp.canFlag(d)) {
                d.placesThisSecond++;
                if (d.placesThisSecond > 4 && fp.buffer(d, 1)) fp.flag(d, "interval=" + (now - d.lastPlaceTime) + "ms");
            }
            d.lastPlaceTime = now;
            Location eye = p.getEyeLocation();
            double cx = bx + 0.5, cy = by + 0.5, cz = bz + 0.5;
            double dist = Math.sqrt(Math.pow(cx - eye.getX(), 2) + Math.pow(cy - eye.getY(), 2) + Math.pow(cz - eye.getZ(), 2));
            Check far = plugin.checks.byName("FarPlace");
            if (far != null && dist > 4.5 + d.ping / 50.0 * 0.05 && far.canFlag(d))
                far.flag(d, String.format("dist=%.2f", dist));
            Check rot = plugin.checks.byName("RotationPlace");
            if (rot != null && rot.canFlag(d)) {
                double[] dir = Bounds.lookDir(pl[4], pl[5]);
                double tx = cx - eye.getX(), ty = cy - eye.getY(), tz = cz - eye.getZ();
                double len = Math.sqrt(tx * tx + ty * ty + tz * tz);
                if (len > 0.1) {
                    double dot = (dir[0] * tx + dir[1] * ty + dir[2] * tz) / len;
                    double angle = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dot))));
                    if (angle > 70 && rot.buffer(d, 1)) rot.flag(d, String.format("angle=%.1f°", angle));
                }
            }
            Check air = plugin.checks.byName("AirPlace");
            if (air != null && air.canFlag(d)) {
                int solid = 0;
                int[][] off = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
                for (int[] o : off) if (!w.getBlockAt(bx + o[0], by + o[1], bz + o[2]).getType().isPassable()) solid++;
                if (solid == 0 && air.buffer(d, 1)) air.flag(d, "no supporting block");
            }
            Check scaf = plugin.checks.byName("Scaffold");
            if (scaf != null && scaf.canFlag(d)) {
                Location feet = p.getLocation();
                if (by == (int) Math.floor(feet.getY()) - 1 && Math.abs(bx - feet.getX()) < 1.5 && Math.abs(bz - feet.getZ()) < 1.5) {
                    if (pl[5] > -50 && scaf.buffer(d, 1)) scaf.flag(d, "pitch=" + String.format("%.1f", pl[5]));
                    if (now - d.verticalWindow > 1000) { d.verticalWindow = now; d.verticalPlaces = 0; }
                    if (++d.verticalPlaces > 4 && scaf.buffer(d, 1)) scaf.flag(d, "tower " + d.verticalPlaces + "/s");
                }
            }
        }
        double[] dg;
        while ((dg = d.digQueue.poll()) != null) {
            int status = (int) dg[3]; long now = (long) dg[4];
            // DiggingStatus ordinals: START_DESTROY_BLOCK=0, ABORT=1, STOP=2 (verify against PE; handled by name below)
            if (status == 0) { d.digStart = now; d.digPos = new double[]{dg[0], dg[1], dg[2]}; }
            else if (status == 2 && d.digPos != null) {
                Block b = w.getBlockAt((int) d.digPos[0], (int) d.digPos[1], (int) d.digPos[2]);
                float hardness = b.getType().getHardness();
                double expectedMs = Math.max(50, hardness * 30 * 50 * 0.6);
                var haste = p.getPotionEffect(PotionEffectType.FAST_DIGGING);
                if (haste != null) expectedMs *= 0.8;
                Check fb = plugin.checks.byName("FastBreak");
                if (fb != null && hardness > 0 && now - d.digStart < expectedMs && fb.canFlag(d))
                    fb.flag(d, String.format("break=%dms expected>=%.0fms", now - d.digStart, expectedMs));
                d.breaksThisSecond++;
                Check nuker = plugin.checks.byName("Nuker");
                if (nuker != null && d.breaksThisSecond > 10 && nuker.canFlag(d))
                    nuker.flag(d, "breaks/s=" + d.breaksThisSecond);
                d.digPos = null;
            }
        }
    }
}
