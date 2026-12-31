package dev.kingbrezz.atlas.api;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import java.util.UUID;

public final class AtlasAPI {
    public static Atlas plugin(){return Atlas.get();}
    public static PlayerData data(UUID id){return Atlas.get().players.get(id);}
    public static Check check(String n){return Atlas.get().registry.get(n);}
    public static boolean bypass(org.bukkit.entity.Player p){return p.hasPermission("atlas.bypass");}
    public static final class FlagEvent extends Event implements Cancellable {
        private static final HandlerList H=new HandlerList();
        private final PlayerData d;private final Check c;private final double vl;private final String v;private boolean cancel;
        public FlagEvent(PlayerData d,Check c,double vl,String v){super(true);this.d=d;this.c=c;this.vl=vl;this.v=v;}
        public PlayerData data(){return d;}public Check check(){return c;}public double vl(){return vl;}public String verbose(){return v;}
        public boolean isCancelled(){return cancel;}public void setCancelled(boolean b){cancel=b;}
        public HandlerList getHandlers(){return H;}public static HandlerList getHandlerList(){return H;}
    }
    public static final class PunishEvent extends Event implements Cancellable {
        private static final HandlerList H=new HandlerList();
        private final PlayerData d;private final Check c;private final String cmd;private boolean cancel;
        public PunishEvent(PlayerData d,Check c,String cmd){super(true);this.d=d;this.c=c;this.cmd=cmd;}
        public PlayerData data(){return d;}public Check check(){return c;}public String command(){return cmd;}
        public boolean isCancelled(){return cancel;}public void setCancelled(boolean b){cancel=b;}
        public HandlerList getHandlers(){return H;}public static HandlerList getHandlerList(){return H;}
    }
}
