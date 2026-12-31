package dev.kingbrezz.atlas.checks;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.check.CheckManager;
import dev.kingbrezz.atlas.data.PlayerData;
import dev.kingbrezz.atlas.util.Bounds;
import dev.kingbrezz.atlas.util.WorldUtil;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;

public final class MovementChecks {
    public static void register(AtlasPlugin plugin, CheckManager m) {
        m.add(new Simple(plugin, "Simulation", "movement", "simulation", "Heuristic motion model: gravity + friction envelope (not full physics prediction)."));
        m.add(new Simple(plugin, "Fly", "movement", "fly", "Vertical hover / sustained ascent without jump or velocity."));
        m.add(new Simple(plugin, "Speed", "movement", "speed", "Horizontal speed above attribute/effect/ice-adjusted envelope."));
        m.add(new Simple(plugin, "Step", "movement", "step", "Vertical step above 0.6 blocks without jump/velocity (step hack)."));
        m.add(new Simple(plugin, "Phase", "movement", "phase", "Movement into solid collision (phase / noclip)."));
        m.add(new Simple(plugin, "GroundSpoof", "movement", "groundspoof", "Client claims onGround while server collision says airborne."));
        m.add(new Simple(plugin, "NoFall", "movement", "nofall", "Fall distance manipulation to avoid fall damage."));
        m.add(new Simple(plugin, "Jesus", "movement", "jesus", "Walking on liquid without swimming / frost walker / vehicle."));
        m.add(new Simple(plugin, "NoSlow", "movement", "noslow", "Full speed while using an item (no-slowdown)."));
        m.add(new Simple(plugin, "Velocity", "movement", "velocity", "Knockback compliance: ignores applied velocity (anti-kb)."));
        m.add(new Simple(plugin, "Timer", "movement", "timer", "Movement packet rate faster than realtime (timer / speed packet abuse)."));
    }
    public static final class Simple extends Check {
        public Simple(AtlasPlugin p, String n, String cat, String key, String desc) { super(p, n, cat, key, desc); }
    }

    /** Runs on tick thread for each position-changing flying sample. */
    public static void process(AtlasPlugin plugin, PlayerData d, Player p, double[] s,
                               boolean ground, boolean liquid, boolean climbing) {
        double x = s[0], y = s[1], z = s[2];
        double[] prev = d.lastProcessed;
        d.lastProcessed = new double[]{x, y, z, s[6]};
        if (prev == null) return;
        double dx = x - prev[0], dy = y - prev[1], dz = z - prev[2];
        double horiz = Math.sqrt(dx * dx + dz * dz);
        long dt = Math.max(1, (long) s[6] - (long) prev[3]);
        double scale = 50.0 / dt; // normalize to per-tick
        double hSpeed = horiz * scale, vSpeed = dy * scale;
        d.prevDy = dy;
        World w = p.getWorld();
        boolean exemptMotion = d.anyExempt("velocity", "flight", "elytra", "vehicle", "chunk")
                || d.gliding || d.flying || p.isInsideVehicle() || p.isSwimming() || climbing
                || p.hasPotionEffect(PotionEffectType.LEVITATION) || p.hasPotionEffect(PotionEffectType.SLOW_FALLING);
        Check sim = plugin.checks.byName("Simulation");
        if (sim != null && !exemptMotion && !ground && sim.canFlag(d)) {
            double expected = (d.prevExpectedDy - 0.08) * 0.98;
            d.prevExpectedDy = vSpeed;
            if (vSpeed > expected + 0.12 && sim.buffer(d, vSpeed - expected))
                sim.flag(d, String.format("dy=%.3f expected=%.3f", vSpeed, expected));
        } else d.prevExpectedDy = vSpeed;
        Check fly = plugin.checks.byName("Fly");
        if (fly != null && !exemptMotion && fly.canFlag(d)) {
            if (!ground && Math.abs(vSpeed) < 0.005 && !liquid) {
                if (fly.buffer(d, 1)) fly.flag(d, "hover");
            } else if (vSpeed > 0.45 && !ground) {
                if (fly.buffer(d, vSpeed)) fly.flag(d, String.format("ascent=%.3f", vSpeed));
            } else fly.reward(d);
        }
        Check speed = plugin.checks.byName("Speed");
        if (speed != null && !exemptMotion && speed.canFlag(d) && ground) {
            double base = p.getWalkSpeed() * 1.6;
            if (d.sprinting) base *= 1.3;
            var eff = p.getPotionEffect(PotionEffectType.SPEED);
            if (eff != null) base *= 1 + 0.2 * (eff.getAmplifier() + 1);
            Material below = w.getBlockAt((int) Math.floor(x), (int) Math.floor(y - 0.2), (int) Math.floor(z)).getType();
            if (below == Material.ICE || below == Material.PACKED_ICE || below == Material.BLUE_ICE || below == Material.FROSTED_ICE)
                base *= 1.4;
            if (hSpeed > base + 0.08 && speed.buffer(d, hSpeed - base))
                speed.flag(d, String.format("speed=%.3f max=%.3f", hSpeed, base));
        }
        Check step = plugin.checks.byName("Step");
        if (step != null && !exemptMotion && dy > 0.6 && dy < 1.2 && step.canFlag(d)) {
            Material at = w.getBlockAt((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)).getType();
            String mn = at.name();
            if (!mn.contains("STAIRS") && !mn.contains("SLAB") && step.buffer(d, dy))
                step.flag(d, String.format("step=%.2f", dy));
        }
        Check phase = plugin.checks.byName("Phase");
        if (phase != null && !exemptMotion && horiz + Math.abs(dy) > 0.05 && phase.canFlag(d)) {
            BoundingBox box = new BoundingBox(x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3);
            if (WorldUtil.collides(w, box) && phase.buffer(d, 1)) {
                phase.flag(d, "inside solid collision");
                plugin.setbacks.setback(d);
            }
        }
        Check jesus = plugin.checks.byName("Jesus");
        if (jesus != null && liquid && !p.isSwimming() && !p.isInsideVehicle() && jesus.canFlag(d)) {
            boolean frost = p.getInventory().getBoots() != null
                    && p.getInventory().getBoots().containsEnchantment(org.bukkit.enchantments.Enchantment.FROST_WALKER);
            if (!frost && jesus.buffer(d, 1)) jesus.flag(d, "on liquid");
        }
        Check noslow = plugin.checks.byName("NoSlow");
        if (noslow != null && p.isHandRaised() && ground && !exemptMotion && noslow.canFlag(d)) {
            double max = p.getWalkSpeed() * 1.6 * 0.25 + 0.05;
            if (hSpeed > max && noslow.buffer(d, hSpeed - max))
                noslow.flag(d, String.format("speed=%.3f while using item", hSpeed));
        }
        Check vel = plugin.checks.byName("Velocity");
        if (vel != null && d.pendingVelocity != null && vel.canFlag(d)) {
            long elapsed = System.currentTimeMillis() - d.pendingVelocityTime;
            long window = d.ping + 150;
            if (elapsed > window) {
                double expH = Math.sqrt(d.pendingVelocity[0] * d.pendingVelocity[0] + d.pendingVelocity[2] * d.pendingVelocity[2]);
                if (expH > 0.15 && horiz < expH * 0.3 && vel.buffer(d, 1))
                    vel.flag(d, String.format("kb response=%.2f of %.2f", horiz, expH));
                d.pendingVelocity = null;
            }
        }
    }
}
