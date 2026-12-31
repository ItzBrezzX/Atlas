package dev.kingbrezz.atlas.listener;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerVelocityEvent;

public final class MovementListener implements Listener {
    private final Atlas plugin; public MovementListener(Atlas p){plugin=p;}
    private Check c(String n){return plugin.registry.get(n);}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void onMove(PlayerMoveEvent e){
        PlayerData d=plugin.players.get(e.getPlayer());if(d==null)return;
        var f=e.getFrom();var t=e.getTo();if(t==null)return;long now=System.currentTimeMillis();
        double x=t.getX(),y=t.getY(),z=t.getZ();
        Check inv=c("Invalid");
        if(inv!=null&&(Double.isNaN(x)||Double.isNaN(y)||Double.isNaN(z)||Double.isInfinite(x)||Double.isInfinite(y)||Double.isInfinite(z)||Math.abs(x)>3e7||Math.abs(y)>3e7||Math.abs(z)>3e7)){inv.flag(d,"NaN/out-of-world");e.setCancelled(true);return;}
        Check bp=c("BadPackets");
        if(bp!=null&&Math.abs(t.getPitch())>90.01){bp.flag(d,"pitch="+t.getPitch());e.setCancelled(true);return;}
        d.moveQueue.add(new double[]{x,y,z,t.getYaw(),t.getPitch(),e.getPlayer().isOnGround()?1:0,now});
        d.lastMove=new double[]{x,y,z,t.getYaw(),t.getPitch(),now};
        d.rotations.add(new double[]{t.getYaw(),t.getPitch(),now});
        if(f.getWorld()==t.getWorld()&&f.distanceSquared(t)>1e-6){
            Check timer=c("Timer");
            if(timer!=null){
                if(d.lastMoveTime>0)d.moveBalance+=50-(now-d.lastMoveTime);
                d.moveBalance=Math.min(d.moveBalance,plugin.config.main().getDouble("timer.drift",120)+500);
                d.lastMoveTime=now;
                if(d.moveBalance>plugin.config.main().getDouble("timer.drift",120))timer.flag(d,String.format("bal=%.0fms",d.moveBalance));
            }
        }
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void onVelocity(PlayerVelocityEvent e){
        PlayerData d=plugin.players.get(e.getPlayer());if(d==null)return;
        d.pendingVel=new double[]{e.getVelocity().getX(),e.getVelocity().getY(),e.getVelocity().getZ()};
        d.pendingVelTime=System.currentTimeMillis();
        d.exempt("velocity",plugin.config.main().getInt("settings.max-velocity-ticks",60));
    }
}
