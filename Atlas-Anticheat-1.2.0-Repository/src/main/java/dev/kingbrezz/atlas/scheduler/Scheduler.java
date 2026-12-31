package dev.kingbrezz.atlas.scheduler;

import dev.kingbrezz.atlas.util.Util;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public abstract class Scheduler {
    public interface Task{void cancel();}
    protected final List<Task> tasks=new CopyOnWriteArrayList<>();
    protected Task track(Task t){tasks.add(t);return t;}
    public void cancelAll(){tasks.forEach(Task::cancel);tasks.clear();}
    public abstract boolean folia();
    public abstract void sync(Runnable r);
    public abstract void async(Runnable r);
    public abstract void player(Player p,Runnable r);
    public abstract Task timer(Runnable r,long d,long per);
    public abstract Task playerTimer(Player p,Runnable r,long d,long per);
    public static Scheduler create(Plugin p){return Util.ServerPlatform.folia()?new Folia(p):new BukkitAdapter(p);}

    static final class BukkitAdapter extends Scheduler {
        private final Plugin p; BukkitAdapter(Plugin p){this.p=p;}
        public boolean folia(){return false;}
        public void sync(Runnable r){Bukkit.getScheduler().runTask(p,r);}
        public void async(Runnable r){Bukkit.getScheduler().runTaskAsynchronously(p,r);}
        public void player(Player pl,Runnable r){sync(r);}
        public Task timer(Runnable r,long d,long per){
            BukkitTask scheduled=Bukkit.getScheduler().runTaskTimer(p,r,d,per);
            return track(scheduled::cancel);
        }
        public Task playerTimer(Player pl,Runnable r,long d,long per){return timer(r,d,per);}
    }
    static final class Folia extends Scheduler {
        private final Plugin p; private final Object g,a; private final Method gr,gt,ar,at,er,et,tc;
        Folia(Plugin p){this.p=p;try{
            Object s=Bukkit.getServer();
            g=s.getClass().getMethod("getGlobalRegionScheduler").invoke(s);
            a=s.getClass().getMethod("getAsyncScheduler").invoke(s);
            Class<?> st=Class.forName("io.papermc.paper.threadedregions.scheduler.ScheduledTask");
            Class<?> pc=Class.forName("org.bukkit.entity.Player");
            Class<?> es=pc.getMethod("getScheduler").getReturnType();
            gr=g.getClass().getMethod("run",Plugin.class,Consumer.class);
            gt=g.getClass().getMethod("runAtFixedRate",Plugin.class,Consumer.class,long.class,long.class);
            ar=a.getClass().getMethod("runNow",Plugin.class,Consumer.class);
            at=a.getClass().getMethod("runAtFixedRate",Plugin.class,Consumer.class,long.class,long.class,TimeUnit.class);
            er=es.getMethod("run",Plugin.class,Consumer.class,Runnable.class);
            et=es.getMethod("runAtFixedRate",Plugin.class,Consumer.class,Runnable.class,long.class,long.class);
            tc=st.getMethod("cancel");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
        public boolean folia(){return true;}
        private Consumer<Object> w(Runnable r){return t->r.run();}
        private Task t(Object o){return track(()->{try{tc.invoke(o);}catch(ReflectiveOperationException ignored){}});}
        public void sync(Runnable r){try{gr.invoke(g,p,w(r));}catch(ReflectiveOperationException e){r.run();}}
        public void async(Runnable r){try{ar.invoke(a,p,w(r));}catch(ReflectiveOperationException e){r.run();}}
        public void player(Player pl,Runnable r){try{er.invoke(pl.getClass().getMethod("getScheduler").invoke(pl),p,w(r),(Runnable)()->{});}catch(ReflectiveOperationException e){sync(r);}}
        public Task timer(Runnable r,long d,long per){try{return t(gt.invoke(g,p,w(r),Math.max(1,d),Math.max(1,per)));}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
        public Task playerTimer(Player pl,Runnable r,long d,long per){try{return t(et.invoke(pl.getClass().getMethod("getScheduler").invoke(pl),p,w(r),(Runnable)()->{},Math.max(1,d),Math.max(1,per)));}catch(ReflectiveOperationException e){return timer(r,d,per);}}
    }
}
