package dev.kingbrezz.atlas.listener;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import dev.kingbrezz.atlas.engine.Analytics;
import dev.kingbrezz.atlas.engine.TickEngine;
import dev.kingbrezz.atlas.util.Util;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import java.util.ArrayList;

public final class CombatListener implements Listener {
    private final Atlas plugin; public CombatListener(Atlas p){plugin=p;}
    private Check c(String n){return plugin.registry.get(n);}
    private void combatFlag(PlayerData d,String name,String v){
        Check c=c(name);if(c!=null)c.flag(d,v);
        d.combatWindow.add(System.currentTimeMillis());
        Check imp=c("Improbable");
        if(imp!=null){long now=System.currentTimeMillis();int n=0;for(long t:d.combatWindow)if(now-t<3000)n++;if(n>=4)imp.flag(d,"combat flags/3s="+n);}
    }
    @EventHandler
    public void onSwing(PlayerAnimationEvent e){
        if(e.getAnimationType()!=PlayerAnimationType.ARM_SWING)return;
        PlayerData d=plugin.players.get(e.getPlayer());if(d==null)return;
        long now=System.currentTimeMillis();d.lastSwing=now;
        if(now-d.lastDig>150&&now-d.lastPlace>150){
            synchronized(d.swings){d.swings.add(now);
                if(d.swings.size()>=40){
                    long[] arr=new long[d.swings.size()];int i=0;for(long t:d.swings)arr[i++]=t;
                    double[] iv=new double[arr.length-1];for(int j=0;j<iv.length;j++)iv[j]=arr[j+1]-arr[j];
                    Analytics.Statistics st=Analytics.Statistics.of(iv);
                    double maxCps=plugin.config.main().getDouble("autoclicker.max-cps",16);
                    if(st.blatant(maxCps))combatFlag(d,"AutoClicker",String.format("cps=%.1f",st.cps));
                    if(st.suspicious(maxCps))combatFlag(d,"AutoClickerStats",String.format("cps=%.1f sd=%.1f kurt=%.1f H=%.2f",st.cps,st.sd,st.kurt,st.entropy));
                }}
        }
    }
    @EventHandler
    public void onAttack(EntityDamageByEntityEvent e){
        if(!(e.getDamager() instanceof Player p))return;
        PlayerData d=plugin.players.get(p);if(d==null)return;
        long now=System.currentTimeMillis();d.lastAttack=now;
        synchronized(d.attacks){d.attacks.add(now);}
        d.attackQueue.add(new long[]{e.getEntity().getEntityId(),now});
        if(p.isHandRaised())combatFlag(d,"Killaura","attack while using item");
        if(d.inventoryOpen)combatFlag(d,"Killaura","inventory open");
        if(now-d.lastSwing>100)combatFlag(d,"Killaura","no swing");
        int recent=0;synchronized(d.attacks){for(long t:d.attacks)if(now-t<50)recent++;}
        if(recent>2)combatFlag(d,"Killaura","multi aura");
        if(p.isBlocking())combatFlag(d,"AutoBlock","attack while blocking");
        if(d.sprinting){int r2=0;synchronized(d.attacks){for(long t:d.attacks)if(now-t<600)r2++;}if(r2>1)combatFlag(d,"KeepSprint","sprint kept through hits");}
        if(p.getFallDistance()>0&&TickEngine.ground(p.getWorld(),p.getLocation().getX(),p.getLocation().getY(),p.getLocation().getZ()))combatFlag(d,"Criticals","fake crit on ground");
        // reach per-entity + hitbox
        double[] eye=d.lastMove;
        var hist=d.targetHistory.get(e.getEntity().getEntityId());
        if(eye!=null&&hist!=null){
            double ex=eye[0],ey=eye[1]+1.62,ez=eye[2];
            double dist=Analytics.ReachPredictor.distance(now,d.ping,ex,ey,ez,new ArrayList<>(hist));
            double th=plugin.config.main().getDouble("reach.threshold",0.03);
            if(dist>3.0+th)combatFlag(d,"Reach",String.format("dist=%.3f",dist));
            double[] dir=TickEngine.look(eye[3],eye[4]);
            double[] box=latest(hist,now-d.ping);
            if(box!=null&&!rayHits(ex,ey,ez,dir,box,0.1,6.0))combatFlag(d,"Hitbox","ray missed expanded box");
        }
        synchronized(d.rotations){
            if(d.rotations.size()>=20){
                double[] yaw=new double[20];long[] t=new long[20];int i=0;
                for(double[] r:d.rotations){if(i>=20)break;yaw[i]=r[0];t[i]=(long)r[2];i++;}
                Analytics.AimJerk aj=Analytics.AimJerk.of(yaw,t);
                if(aj.robotic||aj.snap)combatFlag(d,"Aim",String.format("gcd=%.0f snap=%s",aj.gcd,aj.snap));
                if(aj.smoothing)combatFlag(d,"AimJerk",String.format("jerkSd=%.1f",aj.jerkSd));
            }
        }
    }
    @EventHandler
    public void onBow(EntityShootBowEvent e){
        if(!(e.getEntity() instanceof Player p))return;
        PlayerData d=plugin.players.get(p);if(d==null)return;
        if(d.bowUseStart>0&&System.currentTimeMillis()-d.bowUseStart<300)combatFlag(d,"FastBow","charge too fast");
        d.bowUseStart=0;
    }
    private double[] latest(Util.EvictingList<double[]> h,long target){
        double[] best=null;long bd=Long.MAX_VALUE;
        for(double[] s:h){long d=Math.abs((long)s[0]-target);if(d<bd){bd=d;best=s;}}
        return bd<1000?best:null;
    }
    private boolean rayHits(double ox,double oy,double oz,double[] dir,double[] b,double expand,double maxDist){
        double mnX=b[1]-expand,mnY=b[2]-expand,mnZ=b[3]-expand,mxX=b[4]+expand,mxY=b[5]+expand,mxZ=b[6]+expand;
        double tmin=0,tmax=maxDist;
        double[] o={ox,oy,oz},mn={mnX,mnY,mnZ},mx={mxX,mxY,mxZ};
        for(int i=0;i<3;i++){
            if(Math.abs(dir[i])<1e-9){if(o[i]<mn[i]||o[i]>mx[i])return false;}
            else{double t1=(mn[i]-o[i])/dir[i],t2=(mx[i]-o[i])/dir[i];if(t1>t2){double t=t1;t1=t2;t2=t;}tmin=Math.max(tmin,t1);tmax=Math.min(tmax,t2);if(tmin>tmax)return false;}
        }
        return true;
    }
}
