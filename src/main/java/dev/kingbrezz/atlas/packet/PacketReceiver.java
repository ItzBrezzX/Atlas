package dev.kingbrezz.atlas.packet;

import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.DiggingAction;
import com.github.retrooper.packetevents.protocol.world.Location;
import com.github.retrooper.packetevents.wrapper.play.client.*;
import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import dev.kingbrezz.atlas.util.Bounds;
import dev.kingbrezz.atlas.util.MathUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Netty-thread packet intake. Pure math + queues only; world access happens in TickProcessor. */
public final class PacketReceiver extends PacketListenerAbstract {
    private final AtlasPlugin plugin;
    /** entityId -> ring of [timeMs, minX,minY,minZ,maxX,maxY,maxZ] updated on tick. */
    public final Map<Integer, Deque<double[]>> targetHistory = new ConcurrentHashMap<>();
    private final Map<String, Double> timerBalance = new ConcurrentHashMap<>();
    private final Map<String, Long> timerLast = new ConcurrentHashMap<>();

    public PacketReceiver(AtlasPlugin plugin) { this.plugin = plugin; }

    private Check c(String n) { return plugin.checks.byName(n); }

    @Override
    public void onPacketReceive(PacketReceiveEvent event) {
        Player p = event.getPlayer();
        if (p == null) return;
        PlayerData d = plugin.players.get(p);
        if (d == null) return;
        long now = System.currentTimeMillis();
        d.lastPacket = now;
        d.ping = Math.max(0, p.getPing());
        d.clientVersion = event.getUser().getClientVersion().name();
        int count = d.packetsThisSecond.incrementAndGet();
        Check spam = c("Spam");
        if (spam != null && spam.enabled() && count > plugin.config.main().getInt("connection.packet-spam-threshold", 300)) {
            spam.flag(d, "packets/s=" + count);
            if (count > plugin.config.main().getInt("connection.packet-spam-threshold", 300) * 2) kick(d, p);
        }
        if (event.getPacketType() == PacketType.Play.Client.PLAYER_FLYING
                || event.getPacketType() == PacketType.Play.Client.PLAYER_POSITION
                || event.getPacketType() == PacketType.Play.Client.PLAYER_POSITION_AND_ROTATION
                || event.getPacketType() == PacketType.Play.Client.PLAYER_ROTATION) {
            WrapperPlayClientPlayerFlying f = new WrapperPlayClientPlayerFlying(event);
            Location loc = f.getLocation();
            double x = loc.getPosition().getX(), y = loc.getPosition().getY(), z = loc.getPosition().getZ();
            double yaw = loc.getYaw(), pitch = loc.getPitch();
            boolean onGround = f.isOnGround();
            Check bpA = c("BadPacketsA"), bpB = c("BadPacketsB");
            if (bpB != null && (Double.isNaN(x) || Double.isNaN(y) || Double.isNaN(z)
                    || Double.isInfinite(x) || Double.isInfinite(y) || Double.isInfinite(z)
                    || Math.abs(x) > 3.0e7 || Math.abs(z) > 3.0e7 || Math.abs(y) > 1.0e7)) {
                bpB.flag(d, "invalid position"); event.setCancelled(true); kick(d, p); return;
            }
            if (bpA != null && Math.abs(pitch) > 90.01) { bpA.flag(d, "pitch=" + pitch); event.setCancelled(true); return; }
            // timer balance
            Check timer = c("Timer");
            if (timer != null && timer.enabled() && f.hasPositionChanged()) {
                double bal = timerBalance.getOrDefault(d.name, 0.0);
                Long last = timerLast.get(d.name);
                if (last != null) bal -= (now - last);
                bal += 50.0;
                bal = Math.min(bal, plugin.config.main().getDouble("timer.drift", 120) + 500);
                timerBalance.put(d.name, bal); timerLast.put(d.name, now);
                double drift = plugin.config.main().getDouble("timer.drift", 120);
                if (bal > drift && timer.canFlag(d)) timer.flag(d, String.format("balance=%.0fms", bal));
            }
            // rotation analytics (aim)
            double[] prev = d.lastFlying;
            if (f.hasRotationChanged()) {
                synchronized (d.rotations) {
                    d.rotations.addLast(new double[]{yaw, pitch, now});
                    while (d.rotations.size() > 60) d.rotations.pollFirst();
                }
                if (prev != null) {
                    double dyaw = MathUtil.wrapDegrees(yaw - prev[3]);
                    Check aimB = c("AimB");
                    if (aimB != null && Math.abs(dyaw) > 35 && now - d.lastAttack < 100 && aimB.canFlag(d))
                        aimB.flag(d, String.format("snap=%.1f°", dyaw));
                    analyzeAim(d);
                }
            }
            d.lastFlying = new double[]{x, y, z, yaw, pitch, now};
            d.moveQueue.add(new double[]{x, y, z, yaw, pitch, onGround ? 1 : 0, now,
                    f.hasPositionChanged() ? 1 : 0, f.hasRotationChanged() ? 1 : 0});
            return;
        }
        if (event.getPacketType() == PacketType.Play.Client.INTERACT_ENTITY) {
            WrapperPlayClientInteractEntity w = new WrapperPlayClientInteractEntity(event);
            if (w.getAction() == WrapperPlayClientInteractEntity.InteractAction.ATTACK) {
                d.lastAttack = now;
                synchronized (d.attacks) { d.attacks.addLast(now); while (d.attacks.size() > 60) d.attacks.pollFirst(); }
                d.attackQueue.add(new long[]{w.getEntityId(), now});
                Check kaA = c("KillauraA"), kaB = c("KillauraB"), kaC = c("KillauraC"), kaD = c("KillauraD");
                if (kaA != null && d.usingItem && kaA.canFlag(d)) kaA.flag(d, "attack while using item");
                if (kaB != null && d.inventoryOpen && kaB.canFlag(d)) kaB.flag(d, "attack with inventory open");
                if (kaC != null && now - d.lastSwing > 100 && kaC.canFlag(d)) kaC.flag(d, "no swing before attack");
                int recent = 0; synchronized (d.attacks) { for (long t : d.attacks) if (now - t < 50) recent++; }
                if (kaD != null && recent > 2 && kaD.canFlag(d)) kaD.flag(d, "attacks/50ms=" + recent);
                reachAndHitbox(event, d, w.getEntityId(), now);
            }
            return;
        }
        if (event.getPacketType() == PacketType.Play.Client.ANIMATION) {
            d.lastSwing = now;
            if (now - d.lastDig > 150 && now - d.lastPlace > 150) {
                synchronized (d.swings) {
                    d.swings.addLast(now);
                    while (d.swings.size() > 100) d.swings.pollFirst();
                    if (d.swings.size() >= 40) analyzeClicks(d);
                }
            }
            return;
        }
        if (event.getPacketType() == PacketType.Play.Client.USE_ITEM) { d.usingItem = true; return; }
        if (event.getPacketType() == PacketType.Play.Client.PLAYER_DIGGING) {
            WrapperPlayClientPlayerDigging w = new WrapperPlayClientPlayerDigging(event);
            d.lastDig = now;
            if (w.getAction() == DiggingAction.RELEASE_USE_ITEM) d.usingItem = false;
            d.digQueue.add(new double[]{w.getBlockPosition().getX(), w.getBlockPosition().getY(),
                    w.getBlockPosition().getZ(), w.getAction().ordinal(), now});
            return;
        }
        if (event.getPacketType() == PacketType.Play.Client.PLAYER_BLOCK_PLACEMENT) {
            WrapperPlayClientPlayerBlockPlacement w = new WrapperPlayClientPlayerBlockPlacement(event);
            d.lastPlace = now;
            double[] lf = d.lastFlying;
            double yaw = lf != null ? lf[3] : 0, pitch = lf != null ? lf[4] : 0;
            d.placeQueue.add(new double[]{w.getBlockPosition().getX(), w.getBlockPosition().getY(),
                    w.getBlockPosition().getZ(), now, yaw, pitch});
            return;
        }
        if (event.getPacketType() == PacketType.Play.Client.HELD_ITEM_CHANGE) {
            WrapperPlayClientHeldItemChange w = new WrapperPlayClientHeldItemChange(event);
            Check bpC = c("BadPacketsC");
            if (bpC != null && (w.getSlot() < 0 || w.getSlot() > 8)) { bpC.flag(d, "slot=" + w.getSlot()); event.setCancelled(true); }
            if (plugin.config.main().getBoolean("settings.reset-item-usage-on-slot-change", true)) d.usingItem = false;
            return;
        }
        if (event.getPacketType() == PacketType.Play.Client.ENTITY_ACTION) {
            WrapperPlayClientEntityAction w = new WrapperPlayClientEntityAction(event);
            String action = w.getAction().name();
            if (action.equals("START_SPRINTING")) d.sprinting = true;
            else if (action.equals("STOP_SPRINTING")) d.sprinting = false;
            else if (action.equals("START_SNEAKING")) d.sneaking = true;
            else if (action.equals("STOP_SNEAKING")) d.sneaking = false;
            else if (action.equals("START_FALL_FLYING")) { d.gliding = true; d.exempt("elytra", 60); }
            return;
        }
        if (event.getPacketType() == PacketType.Play.Client.PLAYER_ABILITIES) {
            WrapperPlayClientPlayerAbilities w = new WrapperPlayClientPlayerAbilities(event);
            d.flying = w.isFlying();
            if (d.flying) d.exempt("flight", 10);
            return;
        }
        if (event.getPacketType() == PacketType.Play.Client.CLIENT_SETTINGS) {
            d.locale = new WrapperPlayClientSettings(event).getLocale();
            return;
        }
        if (event.getPacketType() == PacketType.Play.Client.CLOSE_WINDOW) { d.inventoryOpen = false; return; }
        if (event.getPacketType() == PacketType.Play.Client.TELEPORT_CONFIRM) { d.lastTeleport = now; d.exempt("teleport", 20); return; }
        if (event.getPacketType() == PacketType.Play.Client.VEHICLE_MOVE
                || event.getPacketType() == PacketType.Play.Client.STEER_VEHICLE) { d.exempt("vehicle", 20); }
    }

    private void reachAndHitbox(PacketReceiveEvent event, PlayerData d, int entityId, long now) {
        double[] eye = d.lastFlying;
        if (eye == null) return;
        Deque<double[]> hist = targetHistory.get(entityId);
        if (hist == null) return;
        double[] box = null;
        long target = now - d.ping;
        synchronized (hist) {
            double[] best = null; long bestDiff = Long.MAX_VALUE;
            for (double[] s : hist) {
                long diff = Math.abs((long) s[0] - target);
                if (diff < bestDiff) { bestDiff = diff; best = s; }
            }
            if (best != null && bestDiff < 1000) box = best;
        }
        if (box == null) return;
        double ex = eye[0], ey = eye[1] + 1.62, ez = eye[2];
        Check reach = c("Reach");
        if (reach != null && reach.enabled()) {
            double dist = Bounds.distancePointBox(ex, ey, ez, box[1], box[2], box[3], box[4], box[5], box[6]);
            double threshold = plugin.config.main().getDouble("reach.threshold", 0.03);
            if (dist > 3.0 + threshold && reach.canFlag(d)) {
                reach.flag(d, String.format("distance=%.3f", dist));
                if (plugin.config.main().getBoolean("reach.block-impossible-hits", true) && dist > 3.05)
                    event.setCancelled(true);
            }
        }
        Check hitbox = c("Hitbox");
        if (hitbox != null && hitbox.enabled()) {
            double[] dir = Bounds.lookDir(eye[3], eye[4]);
            boolean hits = Bounds.rayHits(ex, ey, ez, dir[0], dir[1], dir[2],
                    box[1] - 0.1, box[2] - 0.1, box[3] - 0.1, box[4] + 0.1, box[5] + 0.1, box[6] + 0.1, 6.0);
            if (!hits && hitbox.canFlag(d)) hitbox.flag(d, "ray missed expanded hitbox");
        }
    }

    private void analyzeAim(PlayerData d) {
        double[] yaws;
        synchronized (d.rotations) {
            if (d.rotations.size() < 20) return;
            yaws = new double[20]; int i = 0;
            Iterator<double[]> it = d.rotations.descendingIterator();
            double[] arr = new double[20];
            while (it.hasNext() && i < 20) arr[i++] = it.next()[0];
            for (int j = 0; j < 20; j++) yaws[j] = arr[19 - j];
        }
        long[] scaled = new long[19];
        double[] deltas = new double[19];
        for (int i = 0; i < 19; i++) {
            double delta = MathUtil.wrapDegrees(yaws[i + 1] - yaws[i]);
            deltas[i] = delta;
            scaled[i] = Math.round(delta * 32768);
        }
        Check aimA = c("AimA"), aimC = c("AimC");
        long gcd = MathUtil.gcd(scaled);
        double sd = MathUtil.stdDev(deltas);
        if (aimA != null && gcd > 1000 && sd < 2.0 && aimA.canFlag(d))
            aimA.flag(d, "gcd=" + gcd + " sd=" + String.format("%.3f", sd));
        if (aimC != null && sd < 0.001 && Math.abs(deltas[0]) > 0.01 && aimC.canFlag(d))
            aimC.flag(d, "constant rotation deltas");
        if (gcd > 0) d.sensitivityEstimate = Math.min(1.0, 32768.0 / gcd / 32768.0 * 200);
    }

    private void analyzeClicks(PlayerData d) {
        long[] arr;
        synchronized (d.swings) {
            arr = new long[d.swings.size()]; int i = 0;
            for (long t : d.swings) arr[i++] = t;
        }
        double[] intervals = new double[arr.length - 1];
        for (int i = 0; i < intervals.length; i++) intervals[i] = arr[i + 1] - arr[i];
        double mean = 0; for (double v : intervals) mean += v; mean /= intervals.length;
        double sd = MathUtil.stdDev(intervals);
        double cps = 1000.0 / Math.max(mean, 1);
        Check acA = c("AutoClickerA"), acB = c("AutoClickerB");
        double maxCps = plugin.config.main().getDouble("autoclicker.max-cps", 16);
        if (acA != null && cps > maxCps && acA.canFlag(d)) acA.flag(d, String.format("cps=%.1f", cps));
        int dup = 0; for (int i = 1; i < intervals.length; i++) if (Math.abs(intervals[i] - intervals[i-1]) < 1.0) dup++;
        double dupRatio = (double) dup / intervals.length;
        if (acB != null && acB.canFlag(d) && ((sd < 8 && cps > 12) || dupRatio > 0.4))
            acB.flag(d, String.format("cps=%.1f sd=%.1fms dup=%.0f%%", cps, sd, dupRatio * 100));
    }

    private void kick(PlayerData d, Player p) {
        String msg = plugin.lang.get("kick-message", p, Map.of());
        plugin.scheduler.player(p, () -> p.kickPlayer(msg));
    }

    public void startConnectionWatchdog() {
        long timeout = plugin.config.main().getLong("connection.max-transaction-time", 60) * 1000L;
        plugin.scheduler.timer(() -> {
            long now = System.currentTimeMillis();
            for (PlayerData d : plugin.players.all().values()) {
                d.packetsThisSecond.set(0); d.invalidThisSecond.set(0);
                d.breaksThisSecond = 0; d.placesThisSecond = 0;
                if (now - d.lastPacket > timeout) {
                    Player p = Bukkit.getPlayer(d.uuid);
                    if (p != null) kick(d, p);
                }
            }
        }, 20L, 20L);
    }
}
