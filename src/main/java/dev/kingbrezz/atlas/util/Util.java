package dev.kingbrezz.atlas.util;

import org.bukkit.Bukkit;
import org.bukkit.potion.PotionEffectType;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Util {
    private Util(){}
    public static long gcd(long a,long b){a=Math.abs(a);b=Math.abs(b);while(b!=0){long t=b;b=a%b;a=t;}return a;}
    public static long gcd(long[] v){long g=0;for(long x:v){g=gcd(g,x);if(g==1)return 1;}return g;}
    public static double clamp(double v,double lo,double hi){return Math.max(lo,Math.min(hi,v));}
    public static double wrap(double d){d%=360;if(d>=180)d-=360;if(d<-180)d+=360;return d;}
    public static double sd(double[] v){if(v.length==0)return 0;double m=0;for(double x:v)m+=x;m/=v.length;double s=0;for(double x:v)s+=(x-m)*(x-m);return Math.sqrt(s/v.length);}

    public static final class EvictingList<E> extends ArrayList<E> {
        private final int max;
        public EvictingList(int max){this.max=max;}
        @Override public boolean add(E e){boolean r=super.add(e);while(size()>max)remove(0);return r;}
    }
    public static final class Cooldown {
        private final Map<String,Long> map=new ConcurrentHashMap<>();
        public boolean ready(String k,long ms){long n=System.currentTimeMillis();Long l=map.get(k);if(l!=null&&n-l<ms)return false;map.put(k,n);return true;}
        public void reset(String k){map.remove(k);}
    }
    public static final class TimeUtil {
        public static long ms(){return System.currentTimeMillis();}
        public static long ticksToMs(long t){return t*50L;}
    }
    public static final class Pair<A,B>{public final A a;public final B b;public Pair(A a,B b){this.a=a;this.b=b;}}
    public static final class Version {
        public static int protocolish(){String v=Bukkit.getBukkitVersion();try{return Integer.parseInt(v.split("-")[0].split("\\.")[1]);}catch(Exception e){return 20;}}
        public static boolean atLeast(int minor){return protocolish()>=minor;}
    }
    public static final class ServerPlatform {
        public static boolean folia(){try{Class.forName("io.papermc.paper.threadedregions.RegionizedServer");return true;}catch(ClassNotFoundException e){return false;}}
        public static boolean paper(){try{Class.forName("com.destroystokyo.paper.PaperConfig");return true;}catch(ClassNotFoundException e){return false;}}
        public static String name(){return folia()?"Folia":paper()?(Bukkit.getName().contains("Purpur")?"Purpur":"Paper"):"Spigot";}
    }
    public static final class Reflection {
        /** Cross-version potion resolver (names changed 1.20.5+/26.4). */
        public static PotionEffectType effect(String... names){
            for(String n:names){PotionEffectType t=PotionEffectType.getByName(n);if(t!=null)return t;}
            for(String n:names){try{PotionEffectType t=(PotionEffectType)PotionEffectType.class.getField(n.toUpperCase()).get(null);if(t!=null)return t;}catch(Throwable ignored){}}
            return null;
        }
        public static Object invoke(Object target,String method,Object... args){
            try{for(java.lang.reflect.Method m:target.getClass().getMethods())if(m.getName().equals(method)&&m.getParameterCount()==args.length)return m.invoke(target,args);}catch(Throwable ignored){}
            return null;
        }
    }
}
