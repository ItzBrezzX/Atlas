package dev.kingbrezz.atlas.data;

import dev.kingbrezz.atlas.util.Util;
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

    public final Map<Integer,Util.EvictingList<double[]>> targetHistory=new ConcurrentHashMap<>();
    public final Util.EvictingList<Long> combatWindow=new Util.EvictingList<>(40);
    public double moveBalance; public long lastMoveTime,bowUseStart,lastConsume;
    public final UUID uuid; public final String name;
    private final Map<String,State> states=new ConcurrentHashMap<>();
    private final Map<String,Double> groupVl=new ConcurrentHashMap<>();
    private final Map<String,Deque<Long>> groupTimes=new ConcurrentHashMap<>();
    private final Map<String,Boolean> groupOnce=new ConcurrentHashMap<>();
    private final Map<String,Long> exempt=new ConcurrentHashMap<>();
    public static final class State{public double vl,buffer;public int flags;public double lastAlertVl;public boolean punished;
        public void flag(double a){vl+=a;flags++;} public void decay(double f){vl*=f;if(vl<0.01)vl=0;}
        public void reset(){vl=0;buffer=0;flags=0;lastAlertVl=0;punished=false;}}
    public PlayerData(Player p){uuid=p.getUniqueId();name=p.getName();}
    public State state(String c){return states.computeIfAbsent(c,k->new State());}
    public Map<String,State> states(){return states;}
    public double totalVl(){return states.values().stream().mapToDouble(s->s.vl).sum();}
    public double groupVl(String g){return groupVl.getOrDefault(g,0.0);}
    public void addGroupVl(String g,double a,long now,int removeSec){
        groupVl.merge(g,a,Double::sum);
        Deque<Long> q=groupTimes.computeIfAbsent(g,k->new ArrayDeque<>());q.addLast(now);
        long cut=now-removeSec*1000L;
        while(!q.isEmpty()&&q.peekFirst()<cut){q.pollFirst();groupVl.merge(g,-1.0,Double::sum);}
        if(groupVl.getOrDefault(g,0.0)<0)groupVl.put(g,0.0);
    }
    public boolean once(String k){return groupOnce.putIfAbsent(k,Boolean.TRUE)==null;}
    public void exempt(String r,long ticks){exempt.put(r,Util.TimeUtil.ms()+ticks*50L);}
    public boolean exempt(String... rs){long n=Util.TimeUtil.ms();for(String r:rs){Long t=exempt.get(r);if(t!=null&&t>n)return true;}return false;}

    // trackers
    public int ticks; public long joinTime=Util.TimeUtil.ms(),lastVelocity,lastTeleport,lastPacket=Util.TimeUtil.ms();
    public long ping; public String brand="unknown",version="unknown",locale="en_us";
    public boolean alerts=true,verbose,frozen,sprinting,sneaking,gliding,flying,usingItem,inventoryOpen;
    public double[] pendingVel; public long pendingVelTime;
    public Location safe;
    public final ConcurrentLinkedQueue<double[]> moveQueue=new ConcurrentLinkedQueue<>(); // x,y,z,yaw,pitch,onGround,time
    public volatile double[] lastMove; public double[] lastProcessed; public double prevDy,prevExpDy,fallDist;
    public final Util.EvictingList<Long> swings=new Util.EvictingList<>(120);
    public final Util.EvictingList<double[]> rotations=new Util.EvictingList<>(80); // yaw,pitch,time
    public final Util.EvictingList<Long> attacks=new Util.EvictingList<>(80);
    public final ConcurrentLinkedQueue<long[]> attackQueue=new ConcurrentLinkedQueue<>();
    public final ConcurrentLinkedQueue<double[]> placeQueue=new ConcurrentLinkedQueue<>();
    public final ConcurrentLinkedQueue<double[]> digQueue=new ConcurrentLinkedQueue<>();
    public long lastSwing,lastAttack,lastDig,lastPlace,digStart,lastPlaceTime,vertWindow; public double[] digPos;
    public int breaksSec,placesSec,vertPlaces;
    public final AtomicInteger packetsSec=new AtomicInteger();
    public double sensitivity=-1;
    public final Map<String,Long> tightenUntil=new ConcurrentHashMap<>();
}
