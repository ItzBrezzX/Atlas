package dev.kingbrezz.atlas.checks;
import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
public final class PlayerChecks {
    public static void register(Atlas p,Check.Registry r){
        String[][] d={{"Scaffold","scaffold/tower"},{"Tower","tower"},{"FastPlace","place interval"},{"FastBreak","break time"},{"FastUse","use interval"},{"GhostHand","through-wall interact"},{"AirPlace","no-support place"},{"Inventory","inventory actions"},{"BadPackets","invalid packets"},{"Invalid","invalid state"},{"Baritone","pathing bot"}};
        for(String[] x:d)r.add(new Simple(p,x[0],"player",x[1]));
    }
    public static final class Simple extends Check{public Simple(Atlas p,String n,String c,String d){super(p,n,c,d);}}
}
