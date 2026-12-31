package dev.kingbrezz.atlas.engine;

import dev.kingbrezz.atlas.util.Util;
import org.apache.commons.math3.stat.descriptive.moment.Kurtosis;
import org.apache.commons.math3.stat.descriptive.moment.Skewness;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Analytics {
    public static final class Statistics {
        public double mean,sd,skew,kurt,entropy,autocorr,outlier,dup,cps;
        public static Statistics of(double[] v){
            Statistics s=new Statistics();int n=v.length;if(n<4)return s;
            double m=0;for(double x:v)m+=x;m/=n;s.mean=m;s.cps=1000/Math.max(m,1);
            s.sd=Util.sd(v);
            s.skew=new Skewness().evaluate(v);
            s.kurt=new Kurtosis().evaluate(v);
            int dup=0,out=0;for(int i=0;i<n;i++){if(i>0&&Math.abs(v[i]-v[i-1])<1)dup++;if(Math.abs(v[i]-m)>2*s.sd)out++;}
            s.dup=(double)dup/n;s.outlier=(double)out/n;
            int[] bins=new int[20];for(double x:v)bins[Math.min(19,(int)(x/10))]++;
            double h=0;for(int b:bins)if(b>0){double p=(double)b/n;h-=p*Math.log(p)/Math.log(2);}s.entropy=h;
            double num=0,m2=0;for(double x:v)m2+=(x-m)*(x-m);
            for(int i=1;i<n;i++)num+=(v[i]-m)*(v[i-1]-m);
            s.autocorr=m2>1e-12?num/m2:0;
            return s;
        }
        public boolean blatant(double maxCps){return cps>maxCps;}
        public boolean suspicious(double maxCps){return cps>12&&(sd<8||kurt>6||entropy<2.2||autocorr>0.6||dup>0.4)&&cps<=maxCps+8;}
    }
    public static final class AimJerk {
        public double maxOmega,maxJerk,jerkSd,gcd,entropy; public boolean snap,robotic,smoothing;
        public static AimJerk of(double[] yaw,long[] t){
            AimJerk a=new AimJerk();int n=yaw.length;if(n<8)return a;
            double[] om=new double[n-1],al=new double[n-2],jk=new double[n-3],dl=new double[n-1];
            for(int i=0;i<n-1;i++){dl[i]=Util.wrap(yaw[i+1]-yaw[i]);om[i]=dl[i]/Math.max(1,t[i+1]-t[i])*1000;}
            for(int i=0;i<n-2;i++)al[i]=(om[i+1]-om[i])/Math.max(0.001,(t[i+2]-t[i+1])/1000.0);
            for(int i=0;i<n-3;i++)jk[i]=(al[i+1]-al[i])/Math.max(0.001,(t[i+3]-t[i+2])/1000.0);
            for(double x:om)a.maxOmega=Math.max(a.maxOmega,Math.abs(x));
            for(double x:jk)a.maxJerk=Math.max(a.maxJerk,Math.abs(x));
            a.jerkSd=Util.sd(jk);
            a.snap=a.maxOmega>600&&a.maxJerk>20000;
            long[] sc=new long[dl.length];for(int i=0;i<dl.length;i++)sc[i]=Math.round(dl[i]*32768);
            a.gcd=Util.gcd(sc);
            a.robotic=a.gcd>1000&&Util.sd(dl)<2;
            a.smoothing=a.jerkSd<500&&a.maxOmega>120&&Util.sd(dl)>0.05;
            int[] bins=new int[24];for(double d:dl)bins[Math.min(23,(int)((Util.wrap(d)+180)/15))]++;
            double h=0;for(int b:bins)if(b>0){double p=(double)b/dl.length;h-=p*Math.log(p)/Math.log(2);}a.entropy=h;
            return a;
        }
    }
    public static final class Composite {
        private static final Map<String,Double> W=Map.of("Killaura",0.55,"Aim",0.45,"AutoClicker",0.40,"Reach",0.50,"Hitbox",0.35,"Timer",0.30,"Speed",0.30,"Flight",0.35);
        public static final class Verdict{public double suspicion,slope,breach;public boolean flag,tighten;}
        private final Map<String,Deque<double[]>> traj=new ConcurrentHashMap<>();
        public Verdict evaluate(String key,Map<String,Double> vl,double maxVl,long now){
            Verdict v=new Verdict();double prod=1;
            for(var e:vl.entrySet())for(var w:W.entrySet())if(e.getKey().startsWith(w.getKey()))prod*=1-w.getValue()*Math.min(1,e.getValue()/maxVl);
            v.suspicion=1-prod;v.flag=v.suspicion>0.75;
            Deque<double[]> q=traj.computeIfAbsent(key,k->new ArrayDeque<>());
            double total=vl.values().stream().mapToDouble(Double::doubleValue).sum();
            q.addLast(new double[]{now,total});
            while(!q.isEmpty()&&now-q.peekFirst()[0]>60000)q.pollFirst();
            if(q.size()>=6){double sx=0,sy=0,sxy=0,sxx=0;int n=q.size();
                for(double[] p:q){double x=(p[0]-now)/1000.0;sx+=x;sy+=p[1];sxy+=x*p[1];sxx+=x*x;}
                double den=n*sxx-sx*sx;v.slope=den!=0?(n*sxy-sx*sy)/den:0;
                if(v.slope>0.05)v.breach=(maxVl-total)/v.slope;
                v.tighten=v.breach>0&&v.breach<30;}
            return v;
        }
        public void reset(String k){traj.remove(k);}
    }
    public static final class ReachPredictor {
        public static double distance(long attack,long ping,double ex,double ey,double ez,List<double[]> hist){
            long target=attack-ping;double[] lo=null,hi=null;
            for(double[] h:hist){if(h[0]<=target)lo=h;if(h[0]>=target){hi=h;break;}}
            if(lo==null&&hi==null)return -1;if(lo==null)lo=hi;if(hi==null)hi=lo;
            double t=hi[0]==lo[0]?0:(double)(target-lo[0])/(hi[0]-lo[0]);
            double[] b=new double[6];for(int i=0;i<6;i++)b[i]=lo[i+1]+(hi[i+1]-lo[i+1])*t;
            double dx=Math.max(Math.max(b[0]-ex,0),ex-b[3]);
            double dy=Math.max(Math.max(b[1]-ey,0),ey-b[4]);
            double dz=Math.max(Math.max(b[2]-ez,0),ez-b[5]);
            return Math.sqrt(dx*dx+dy*dy+dz*dz);
        }
    }
}
