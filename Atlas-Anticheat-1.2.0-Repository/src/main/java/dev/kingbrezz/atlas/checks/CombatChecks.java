package dev.kingbrezz.atlas.checks;
import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
public final class CombatChecks {
    public static void register(Atlas p,Check.Registry r){
        String[][] d={{"Reach","lag-comp reach"},{"Killaura","aura modules"},{"Aim","robotic/snap aim"},{"AutoClicker","cps ceiling"},{"Criticals","fake crits"},{"FastBow","bow charge"},{"AutoBlock","auto block"},{"KeepSprint","keep sprint"},{"Hitbox","expanded hitbox"},{"Angle","look angle"},{"Improbable","improbable combat"}};
        for(String[] x:d)r.add(new Simple(p,x[0],"combat",x[1]));
    }
    public static final class Simple extends Check{public Simple(Atlas p,String n,String c,String d){super(p,n,c,d);}}
}
