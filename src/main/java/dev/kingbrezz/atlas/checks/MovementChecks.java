package dev.kingbrezz.atlas.checks;
import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
public final class MovementChecks {
    public static void register(Atlas p,Check.Registry r){
        String[][] d={{"Flight","fly hover/ascent"},{"Speed","horizontal envelope"},{"Motion","motion envelope"},{"NoFall","fall damage manip"},{"Timer","packet rate"},{"Step","step >0.6"},{"Jesus","liquid walk"},{"NoSlow","no slowdown"},{"Strafe","air strafe"},{"Sprint","sprint abuse"},{"VClip","vertical clip"},{"FastClimb","climb speed"},{"WallClimb","wall climb"},{"Elytra","elytra abuse"},{"BoatFly","boat fly"},{"EntityFlight","entity flight"},{"EntitySpeed","entity speed"},{"AntiLevitation","levitation negation"},{"NoSaddle","no saddle control"},{"Jump","jump abuse"},{"GroundSpoof","onGround spoof"},{"Velocity","anti-kb"},{"Phase","noclip"}};
        for(String[] x:d)r.add(new Simple(p,x[0],"movement",x[1]));
    }
    public static final class Simple extends Check{public Simple(Atlas p,String n,String c,String d){super(p,n,c,d);}}
}
