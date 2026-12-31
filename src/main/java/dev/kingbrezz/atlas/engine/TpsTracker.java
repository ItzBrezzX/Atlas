package dev.kingbrezz.atlas.engine;

import dev.kingbrezz.atlas.AtlasPlugin;

public final class TpsTracker {
    private final AtlasPlugin plugin;
    private volatile double tps = 20.0;
    private long last = System.nanoTime();
    public TpsTracker(AtlasPlugin plugin) { this.plugin = plugin; }
    public void start() {
        last = System.nanoTime();
        plugin.scheduler.timer(() -> {
            long now = System.nanoTime();
            double elapsed = (now - last) / 1e9;
            last = now;
            double inst = Math.min(20.0, 20.0 / Math.max(elapsed, 0.001));
            tps = tps * 0.9 + inst * 0.1;
        }, 20L, 20L);
    }
    public double tps() { return tps; }
}
