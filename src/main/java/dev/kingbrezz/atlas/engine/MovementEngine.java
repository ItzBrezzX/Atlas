package dev.kingbrezz.atlas.engine;

import dev.kingbrezz.atlas.util.Util;
import org.joml.primitives.AABBd;
import org.joml.Vector3d;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Two-tick-ahead client physics envelope (Grim-style advantage accumulator). */
public final class MovementEngine {
    public static final class State {
        public final Vector3d pos=new Vector3d(), vel=new Vector3d();
        public boolean onGround,sprint,sneak,exempt;
        public double walkSpeed=0.2, slip=0.6; public int jumpBoost,speedLevel; public double ping,tps=20;
    }
    public static final class Result { public double advantage,offset; public boolean flag,setback,immediate; public String verbose=""; }
    private static final double TH=0.001, IMM=0.1, MAX=1.0, CEIL=4.0, DECAY=0.999;
    private final Map<String,double[]> adv=new ConcurrentHashMap<>();

    public Result evaluate(String key,State s,Vector3d actual){
        Result r=new Result();
        double[] a=adv.computeIfAbsent(key,k->new double[1]);
        a[0]*=DECAY;
        if(s.exempt||s.tps<17){a[0]=Math.max(0,a[0]-0.02);r.advantage=a[0];return r;}
        double f=s.slip*0.91;
        double speed=(s.walkSpeed/2.0)*(1+0.2*s.speedLevel);
        double accel=speed*(0.16277136/(f*f*f));
        double best=Double.MAX_VALUE;
        Vector3d p=new Vector3d(), v=new Vector3d();
        for(int fw=-1;fw<=1;fw++)for(int st=-1;st<=1;st++)for(int jump=0;jump<=1;jump++){
            p.set(s.pos); v.set(s.vel); boolean ground=s.onGround;
            for(int t=0;t<2;t++){
                double inF=fw*0.98*(s.sprint?1.3:1)*(s.sneak?0.3:1);
                double inS=st*0.98*(s.sprint?1.3:1)*(s.sneak?0.3:1);
                double yaw=Math.atan2(-v.x,v.z); double sin=Math.sin(yaw),cos=Math.cos(yaw);
                v.x+=accel*(inS*cos-inF*sin); v.z+=accel*(inF*cos+inS*sin);
                if(t==0&&jump==1&&ground){v.y=0.42+0.1*s.jumpBoost;if(s.sprint){v.x-=sin*0.2;v.z+=cos*0.2;}}
                v.y=(v.y-0.08)*0.98;
                if(ground){v.x*=f;v.z*=f;}else{v.x*=0.91;v.z*=0.91;}
                p.add(v); ground=false;
                if(t==0){double d=p.distance(actual);if(d<best)best=d;}
            }
        }
        double slack=TH+Math.max(0,(s.ping-50)/1000.0)*0.05+(20-Math.min(20,s.tps))*0.002;
        r.offset=Math.max(0,best-slack);
        a[0]=Math.min(CEIL,a[0]+r.offset);
        r.advantage=a[0];
        r.immediate=r.offset>IMM;
        r.setback=r.immediate||a[0]>MAX;
        r.flag=r.offset>0.02;
        r.verbose=String.format("off=%.4f adv=%.3f",r.offset,a[0]);
        if(r.setback)a[0]=0;
        return r;
    }
    public void reset(String k){adv.remove(k);}
    public static AABBd box(double minX,double minY,double minZ,double maxX,double maxY,double maxZ){return new AABBd(minX,minY,minZ,maxX,maxY,maxZ);}
    public static boolean intersects(AABBd a,AABBd b){return a.intersectsAABB(b);}
    public static double pointBox(Vector3d p,AABBd b){
        double dx=Math.max(Math.max(b.minX-p.x,0),p.x-b.maxX);
        double dy=Math.max(Math.max(b.minY-p.y,0),p.y-b.maxY);
        double dz=Math.max(Math.max(b.minZ-p.z,0),p.z-b.maxZ);
        return Math.sqrt(dx*dx+dy*dy+dz*dz);
    }
}
