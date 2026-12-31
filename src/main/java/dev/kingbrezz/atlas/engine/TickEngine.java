package dev.kingbrezz.atlas.engine;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.data.PlayerData;
import dev.kingbrezz.atlas.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;
import org.joml.Vector3d;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class TickEngine {
    private final Atlas plugin;
    private volatile double tps=20; private long last=System.nanoTime();
    private final Map<Player,dev.kingbrezz.atlas.scheduler.Scheduler.Task> tasks=new ConcurrentHashMap<>();
    public final MovementEngine movement=new MovementEngine();
    public final Analytics.Composite composite=new Analytics.Composite();
    public TickEngine(Atlas p){plugin=p;}
    public double tps(){return tps;}
    public void start(){
        last=System.nanoTime();
        plugin.scheduler.timer(()->{long n=System.nanoTime();double e=(n-last)/1e9;last=n;tps=tps*0.9+Math.min(20,20/Math.max(e,0.001))*0.1;},20,20);
        plugin.scheduler.timer(()->{for(PlayerData d:plugin.players.all().values()){for(var e:d.states().entrySet()){e.getValue().decay(plugin.config.main().getDouble("simulation.setback-decay-multiplier",0.999));e.getValue().buffer=Math.max(0,e.getValue().buffer-0.05);}d.packetsSec.set(0);d.breaksSec=0;d.placesSec=0;}},20,20);
    }
    public void startPlayer(Player p,PlayerData d){tasks.put(p,plugin.scheduler.playerTimer(p,()->tick(p,d),1,1));}
    public void stopPlayer(Player p){var t=tasks.remove(p);if(t!=null)t.cancel();}
    private Check c(String n){return plugin.registry.get(n);}
    private void flag(String n,PlayerData d,String v){Check c=c(n);if(c!=null)c.flag(d,v);}

    private void tick(Player p,PlayerData d){
        if(!p.isOnline())return;
        d.ticks++; World w=p.getWorld();
        // target history
        for(Entity e:p.getNearbyEntities(6,6,6)){
            if(!(e instanceof LivingEntity))continue;
            BoundingBox bb=e.getBoundingBox();
            double[] snap={Util.TimeUtil.ms(),bb.getMinX(),bb.getMinY(),bb.getMinZ(),bb.getMaxX(),bb.getMaxY(),bb.getMaxZ()};
            d.targetHistory.computeIfAbsent(e.getEntityId(),k->new Util.EvictingList<double[]>(60)).add(snap);
        }
        double[] s;
        while((s=d.moveQueue.poll())!=null){
            double x=s[0],y=s[1],z=s[2];boolean og=s[5]==1;
            if(!w.isChunkLoaded((int)Math.floor(x)>>4,(int)Math.floor(z)>>4)){d.exempt("chunk",20);continue;}
            boolean ground=ground(w,x,y,z), liquid=liquid(w,x,y-0.1,z), climb=climb(w,x,y,z);
            Location loc=new Location(w,x,y,z);
            if(ground&&!liquid&&!climb)d.safe=loc.clone();
            MovementEngine.State st=new MovementEngine.State();
            st.pos.set(x,y,z);
            if(d.lastProcessed!=null){st.vel.set(x-d.lastProcessed[0],y-d.lastProcessed[1],z-d.lastProcessed[2]);}
            st.onGround=ground;st.sprint=d.sprinting;st.sneak=d.sneaking;st.walkSpeed=p.getWalkSpeed();
            st.slip=slip(w.getBlockAt((int)Math.floor(x),(int)Math.floor(y-0.2),(int)Math.floor(z)).getType());
            var jb=p.getPotionEffect(Util.Reflection.effect("jump_boost","JUMP"));if(jb!=null)st.jumpBoost=jb.getAmplifier()+1;
            var sp=p.getPotionEffect(Util.Reflection.effect("speed","SPEED"));if(sp!=null)st.speedLevel=sp.getAmplifier()+1;
            st.exempt=d.exempt("velocity","flight","elytra","vehicle","chunk")||d.gliding||d.flying||p.isInsideVehicle()||p.isSwimming()||climb
                    ||p.hasPotionEffect(Util.Reflection.effect("levitation","LEVITATION"))||p.hasPotionEffect(Util.Reflection.effect("slow_falling","SLOW_FALLING"));
            st.ping=d.ping;st.tps=tps;
            if(d.lastProcessed!=null){
                MovementEngine.Result r=movement.evaluate(p.getName(),st,new Vector3d(x,y,z));
                if(r.flag)flag("Predictive",d,r.verbose);
                if(r.setback)plugin.intervention.setback(d);
                processLegacy(d,p,w,s,ground,liquid,climb);
            }
            d.lastProcessed=new double[]{x,y,z,s[6]};
            Check gs=c("GroundSpoof");if(gs!=null&&og&&!ground&&!liquid&&!climb)gs.flag(d,"onGround spoof");
            Check nf=c("NoFall");if(nf!=null){if(ground)d.fallDist=0;else if(d.prevDy<0)d.fallDist+=-d.prevDy;if(og&&d.fallDist>2.5&&!ground)nf.flag(d,String.format("fall=%.2f",d.fallDist));}
        }
        long[] atk;
        while((atk=d.attackQueue.poll())!=null){
            Entity target=null;for(Entity e:p.getNearbyEntities(6,6,6))if(e.getEntityId()==(int)atk[0]){target=e;break;}
            if(target==null)continue;
            Location eye=p.getEyeLocation(),tc=target.getLocation().add(0,target.getHeight()/2,0);
            Check kaE=c("Angle");if(kaE!=null){double[] dir=look(eye.getYaw(),eye.getPitch());double tx=tc.getX()-eye.getX(),ty=tc.getY()-eye.getY(),tz=tc.getZ()-eye.getZ();double len=Math.sqrt(tx*tx+ty*ty+tz*tz);
                if(len>0.1){double dot=(dir[0]*tx+dir[1]*ty+dir[2]*tz)/len;double ang=Math.toDegrees(Math.acos(Util.clamp(dot,-1,1)));if(ang>60)kaE.flag(d,String.format("angle=%.1f",ang));}}
            Check kaF=c("Killaura");if(kaF!=null&&los(w,eye,tc))kaF.flag(d,"through walls");
        }
        world(d,p,w);
        // composite + adaptive
        java.util.Map<String,Double> vl=new java.util.HashMap<>();for(var e:d.states().entrySet())vl.put(e.getKey(),e.getValue().vl);
        Analytics.Composite.Verdict v=composite.evaluate(p.getName(),vl,20,Util.TimeUtil.ms());
        if(v.flag)flag("Composite",d,String.format("S=%.2f",v.suspicion));
        if(v.tighten)d.tightenUntil.put("global",Util.TimeUtil.ms()+30000);
        if(d.frozen)plugin.intervention.setback(d);
        d.gliding=p.isGliding();if(d.gliding)d.exempt("elytra",20);
    }
    private void processLegacy(PlayerData d,Player p,World w,double[] s,boolean ground,boolean liquid,boolean climb){
        double x=s[0],y=s[1],z=s[2];double[] prev=d.lastProcessed;
        double dx=x-prev[0],dy=y-prev[1],dz=z-prev[2];double horiz=Math.sqrt(dx*dx+dz*dz);
        long dt=Math.max(1,(long)s[6]-(long)prev[3]);double scale=50.0/dt;double h=horiz*scale,v=dy*scale;d.prevDy=dy;
        boolean ex=d.exempt("velocity","flight","elytra","vehicle","chunk")||d.gliding||d.flying||p.isInsideVehicle()||p.isSwimming()||climb;
        Check fly=c("Flight");if(fly!=null&&!ex){if(!ground&&Math.abs(v)<0.005&&!liquid){if(fly.buffer(d,1))fly.flag(d,"hover");}else if(v>0.45&&!ground){if(fly.buffer(d,v))fly.flag(d,String.format("asc=%.3f",v));}else fly.reward(d);}
        Check speed=c("Speed");if(speed!=null&&!ex&&ground){double base=p.getWalkSpeed()*1.6;if(d.sprinting)base*=1.3;var ef=p.getPotionEffect(Util.Reflection.effect("speed","SPEED"));if(ef!=null)base*=1+0.2*(ef.getAmplifier()+1);
            Material b=w.getBlockAt((int)Math.floor(x),(int)Math.floor(y-0.2),(int)Math.floor(z)).getType();if(b==Material.ICE||b==Material.PACKED_ICE||b==Material.BLUE_ICE||b==Material.FROSTED_ICE)base*=1.4;
            if(h>base+0.08&&speed.buffer(d,h-base))speed.flag(d,String.format("spd=%.3f",h));}
        Check step=c("Step");if(step!=null&&!ex&&dy>0.6&&dy<1.2){String mn=w.getBlockAt((int)Math.floor(x),(int)Math.floor(y),(int)Math.floor(z)).getType().name();if(!mn.contains("STAIRS")&&!mn.contains("SLAB")&&step.buffer(d,dy))step.flag(d,String.format("step=%.2f",dy));}
        Check phase=c("Phase");if(phase!=null&&!ex&&horiz+Math.abs(dy)>0.05){BoundingBox box=new BoundingBox(x-0.3,y,z-0.3,x+0.3,y+1.8,z+0.3);if(collides(w,box)&&phase.buffer(d,1)){phase.flag(d,"in solid");plugin.intervention.setback(d);}}
        Check jesus=c("Jesus");if(jesus!=null&&liquid&&!p.isSwimming()&&!p.isInsideVehicle()){boolean frost=p.getInventory().getBoots()!=null&&p.getInventory().getBoots().containsEnchantment(org.bukkit.enchantments.Enchantment.FROST_WALKER);if(!frost&&jesus.buffer(d,1))jesus.flag(d,"on liquid");}
        Check noslow=c("NoSlow");if(noslow!=null&&p.isHandRaised()&&ground&&!ex){double max=p.getWalkSpeed()*1.6*0.25+0.05;if(h>max&&noslow.buffer(d,h-max))noslow.flag(d,String.format("spd=%.3f",h));}
        Check vel=c("Velocity");if(vel!=null&&d.pendingVel!=null){long el=Util.TimeUtil.ms()-d.pendingVelTime;if(el>d.ping+150){double expH=Math.sqrt(d.pendingVel[0]*d.pendingVel[0]+d.pendingVel[2]*d.pendingVel[2]);if(expH>0.15&&horiz<expH*0.3&&vel.buffer(d,1))vel.flag(d,"anti-kb");d.pendingVel=null;}}
    }
    private void world(PlayerData d,Player p,World w){
        double[] pl;
        while((pl=d.placeQueue.poll())!=null){
            int bx=(int)pl[0],by=(int)pl[1],bz=(int)pl[2];long now=(long)pl[3];
            Check fp=c("FastPlace");if(fp!=null&&d.lastPlaceTime>0&&now-d.lastPlaceTime<50){d.placesSec++;if(d.placesSec>4&&fp.buffer(d,1))fp.flag(d,"interval");}
            d.lastPlaceTime=now;
            Location eye=p.getEyeLocation();double cx=bx+0.5,cy=by+0.5,cz=bz+0.5;
            double dist=Math.sqrt(Math.pow(cx-eye.getX(),2)+Math.pow(cy-eye.getY(),2)+Math.pow(cz-eye.getZ(),2));
            Check far=c("AirPlace");if(far!=null&&dist>4.5+d.ping/50.0*0.05)far.flag(d,String.format("dist=%.2f",dist));
            Check rot=c("Scaffold");if(rot!=null){double[] dir=look(pl[4],pl[5]);double tx=cx-eye.getX(),ty=cy-eye.getY(),tz=cz-eye.getZ();double len=Math.sqrt(tx*tx+ty*ty+tz*tz);
                if(len>0.1){double dot=(dir[0]*tx+dir[1]*ty+dir[2]*tz)/len;double ang=Math.toDegrees(Math.acos(Util.clamp(dot,-1,1)));if(ang>70&&rot.buffer(d,1))rot.flag(d,String.format("ang=%.1f",ang));}}
            Check air=c("AirPlace");if(air!=null){int solid=0;int[][] off={{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};for(int[] o:off)if(!w.getBlockAt(bx+o[0],by+o[1],bz+o[2]).getType().isPassable())solid++;if(solid==0&&air.buffer(d,1))air.flag(d,"no support");}
            Check scaf=c("Scaffold");if(scaf!=null){Location feet=p.getLocation();if(by==(int)Math.floor(feet.getY())-1&&Math.abs(bx-feet.getX())<1.5&&Math.abs(bz-feet.getZ())<1.5){if(pl[5]>-50&&scaf.buffer(d,1))scaf.flag(d,"pitch");if(now-d.vertWindow>1000){d.vertWindow=now;d.vertPlaces=0;}if(++d.vertPlaces>4&&scaf.buffer(d,1))scaf.flag(d,"tower");}}
        }
        double[] dg;
        while((dg=d.digQueue.poll())!=null){
            int st=(int)dg[3];long now=(long)dg[4];
            if(st==0){d.digStart=now;d.digPos=new double[]{dg[0],dg[1],dg[2]};}
            else if(st==2&&d.digPos!=null){Block b=w.getBlockAt((int)d.digPos[0],(int)d.digPos[1],(int)d.digPos[2]);float hard=b.getType().getHardness();
                double exp=Math.max(50,hard*30*50*0.6);var haste=p.getPotionEffect(Util.Reflection.effect("haste","FAST_DIGGING"));if(haste!=null)exp*=0.8;
                Check fb=c("FastBreak");if(fb!=null&&hard>0&&now-d.digStart<exp)fb.flag(d,"break fast");
                d.breaksSec++;Check nuk=c("Nuker");if(nuk!=null&&d.breaksSec>10)nuk.flag(d,"breaks/s");d.digPos=null;}
        }
    }
    public static boolean ground(World w,double x,double y,double z){
        BoundingBox feet=new BoundingBox(x-0.3,y-0.06,z-0.3,x+0.3,y,z+0.3);
        for(int bx=(int)Math.floor(x-0.3);bx<=(int)Math.floor(x+0.3);bx++)for(int bz=(int)Math.floor(z-0.3);bz<=(int)Math.floor(z+0.3);bz++)for(int by=(int)Math.floor(y-0.06);by<=(int)Math.floor(y);by++){Block b=w.getBlockAt(bx,by,bz);if(b.getType().isPassable())continue;if(b.getBoundingBox().overlaps(feet))return true;}
        return false;
    }
    public static boolean collides(World w,BoundingBox box){
        for(int bx=(int)Math.floor(box.getMinX());bx<=(int)Math.floor(box.getMaxX());bx++)for(int by=(int)Math.floor(box.getMinY());by<=(int)Math.floor(box.getMaxY());by++)for(int bz=(int)Math.floor(box.getMinZ());bz<=(int)Math.floor(box.getMaxZ());bz++){Block b=w.getBlockAt(bx,by,bz);if(b.getType().isPassable())continue;if(b.getBoundingBox().overlaps(box))return true;}
        return false;
    }
    public static boolean liquid(World w,double x,double y,double z){return w.getBlockAt((int)Math.floor(x),(int)Math.floor(y),(int)Math.floor(z)).isLiquid();}
    public static boolean climb(World w,double x,double y,double z){Material m=w.getBlockAt((int)Math.floor(x),(int)Math.floor(y),(int)Math.floor(z)).getType();return org.bukkit.Tag.CLIMBABLE.isTagged(m)||m==Material.SCAFFOLDING||m==Material.POWDER_SNOW||m==Material.COBWEB||m==Material.BUBBLE_COLUMN||m==Material.HONEY_BLOCK;}
    public static boolean los(World w,Location from,Location to){
        double dx=to.getX()-from.getX(),dy=to.getY()-from.getY(),dz=to.getZ()-from.getZ();double dist=Math.sqrt(dx*dx+dy*dy+dz*dz);if(dist<0.1)return false;dx/=dist;dy/=dist;dz/=dist;
        for(double t=0.2;t<dist;t+=0.2){Block b=w.getBlockAt((int)Math.floor(from.getX()+dx*t),(int)Math.floor(from.getY()+dy*t),(int)Math.floor(from.getZ()+dz*t));if(b.getType().isOccluding()&&b.getBoundingBox().contains(from.getX()+dx*t,from.getY()+dy*t,from.getZ()+dz*t))return true;}
        return false;
    }
    public static double slip(Material m){switch(m){case ICE:case PACKED_ICE:case FROSTED_ICE:return 0.98;case BLUE_ICE:return 0.989;case SLIME_BLOCK:return 0.8;default:return 0.6;}}
    public static double[] look(double yaw,double pitch){double y=-Math.sin(Math.toRadians(pitch));double xz=Math.cos(Math.toRadians(pitch));return new double[]{-xz*Math.sin(Math.toRadians(yaw)),y,xz*Math.cos(Math.toRadians(yaw))};}
}
