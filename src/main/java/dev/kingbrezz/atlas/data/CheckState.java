package dev.kingbrezz.atlas.data;

import java.util.ArrayDeque;
import java.util.Deque;

public final class CheckState {
    public double vl, buffer;
    public long lastFlag, lastAlert;
    public double lastAlertVl;
    public int flags;
    public final Deque<long[]> groupTimes = new ArrayDeque<>(); // [timeMs, groupIndex-encoded] not used; kept simple
    public boolean punishExecuted;

    public void flag(long now, double add) {
        vl += add; flags++; lastFlag = now;
    }
    public void decay(double factor) { vl *= factor; if (vl < 0.01) vl = 0; }
    public void reset() { vl = 0; buffer = 0; flags = 0; punishExecuted = false; lastAlertVl = 0; }
}
