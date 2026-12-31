package dev.kingbrezz.atlas.data;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

public final class PlayerData {
    public final UUID uuid; public final String name;
    private final Map<String, CheckState> states = new ConcurrentHashMap<>();
    private final Map<String, Double> groupVl = new ConcurrentHashMap<>();
    private final Map<String, Deque<Long>> groupTimes = new ConcurrentHashMap<>();
    private final Map<String, Boolean> groupOnce = new ConcurrentHashMap<>();
    private final Map<String, Long> exemptUntil = new ConcurrentHashMap<>();

    // movement (tick-thread owned except lastFlying which is volatile for packet-thread reach)
    public final ConcurrentLinkedQueue<double[]> moveQueue = new ConcurrentLinkedQueue<>(); // x,y,z,yaw,pitch,onGround(0/1),timeMs,hasPos,hasRot
    public volatile double[] lastFlying; // x,y,z,yaw,pitch,timeMs
    public volatile double[] lastProcessed; // x,y,z,timeMs
    public double prevExpectedDy;
    public double prevDy, fallDistance;
    public Location safe;
    public int ticksExisted;
    public long joinTime = System.currentTimeMillis(), lastVelocity, lastTeleport;
    public double[] pendingVelocity; public long pendingVelocityTime;
    public boolean sprinting, sneaking, gliding, usingItem, inventoryOpen, flying;
    public volatile long lastPacket = System.currentTimeMillis(), lastSwing, lastAttack, lastDig, lastPlace;
    public final AtomicInteger packetsThisSecond = new AtomicInteger();
    public final AtomicInteger invalidThisSecond = new AtomicInteger();
    public final Deque<Long> swings = new ArrayDeque<>();
    public final Deque<double[]> rotations = new ArrayDeque<>(); // yaw,pitch,timeMs
    public final Deque<Long> attacks = new ArrayDeque<>();
    public final ConcurrentLinkedQueue<long[]> attackQueue = new ConcurrentLinkedQueue<>(); // entityId,timeMs
    public final ConcurrentLinkedQueue<double[]> placeQueue = new ConcurrentLinkedQueue<>(); // x,y,z,timeMs,yaw,pitch
    public final ConcurrentLinkedQueue<double[]> digQueue = new ConcurrentLinkedQueue<>(); // x,y,z,status,timeMs
    public long digStart; public double[] digPos;
    public int breaksThisSecond;
    public long lastPlaceTime; public int placesThisSecond;
    public int verticalPlaces; public long verticalWindow;
    public boolean alerts = true, verbose, frozen;
    public String brand = "unknown", locale = "en_us";
    public long ping;
    public String clientVersion = "unknown";
    public double sensitivityEstimate = -1;

    public PlayerData(Player p) { uuid = p.getUniqueId(); name = p.getName(); locale = p.getLocale(); }

    public CheckState state(String check) { return states.computeIfAbsent(check, k -> new CheckState()); }
    public Map<String, CheckState> states() { return states; }
    public double groupVl(String g) { return groupVl.getOrDefault(g, 0.0); }
    public void addGroupVl(String g, double add, long now, int removeAfterSec) {
        groupVl.merge(g, add, Double::sum);
        Deque<Long> q = groupTimes.computeIfAbsent(g, k -> new ArrayDeque<>());
        q.addLast(now);
        long cutoff = now - removeAfterSec * 1000L;
        while (!q.isEmpty() && q.peekFirst() < cutoff) { q.pollFirst(); groupVl.merge(g, -1.0, Double::sum); }
        if (groupVl.getOrDefault(g, 0.0) < 0) groupVl.put(g, 0.0);
    }
    public boolean groupOnce(String key) { return groupOnce.putIfAbsent(key, Boolean.TRUE) == null; }
    public void exempt(String reason, long ticks) { exemptUntil.put(reason, System.currentTimeMillis() + ticks * 50L); }
    public boolean exempt(String reason) { Long t = exemptUntil.get(reason); return t != null && t > System.currentTimeMillis(); }
    public boolean anyExempt(String... reasons) { for (String r : reasons) if (exempt(r)) return true; return false; }
    public void clearExemptions() { exemptUntil.clear(); }
    public double totalVl() { return states.values().stream().mapToDouble(s -> s.vl).sum(); }
    public double categoryVl(String cat) { return states.entrySet().stream()
            .filter(e -> e.getKey().toLowerCase().startsWith(cat)).mapToDouble(e -> e.getValue().vl).sum(); }
}
