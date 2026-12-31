package dev.kingbrezz.atlas.api;

import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class AtlasEvents {
    public static class FlagEvent extends Event implements Cancellable {
        private static final HandlerList HANDLERS = new HandlerList();
        private final PlayerData data; private final Check check; private final double vl; private final String verbose;
        private boolean cancelled;
        public FlagEvent(PlayerData data, Check check, double vl, String verbose) {
            super(true); this.data = data; this.check = check; this.vl = vl; this.verbose = verbose;
        }
        public PlayerData getData() { return data; }
        public Check getCheck() { return check; }
        public double getVl() { return vl; }
        public String getVerbose() { return verbose; }
        @Override public boolean isCancelled() { return cancelled; }
        @Override public void setCancelled(boolean c) { cancelled = c; }
        @Override public HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList() { return HANDLERS; }
    }
    public static class PunishEvent extends Event implements Cancellable {
        private static final HandlerList HANDLERS = new HandlerList();
        private final PlayerData data; private final Check check; private final String command;
        private boolean cancelled;
        public PunishEvent(PlayerData data, Check check, String command) {
            super(true); this.data = data; this.check = check; this.command = command;
        }
        public PlayerData getData() { return data; }
        public Check getCheck() { return check; }
        public String getCommand() { return command; }
        @Override public boolean isCancelled() { return cancelled; }
        @Override public void setCancelled(boolean c) { cancelled = c; }
        @Override public HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList() { return HANDLERS; }
    }
}
