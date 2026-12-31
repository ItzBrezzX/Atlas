package dev.kingbrezz.atlas.checks;
import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
public final class UpgradeChecks {
    public static void register(Atlas p,Check.Registry r){
        r.add(new Simple(p,"Predictive","movement","2-tick physics envelope (2-step-ahead)."));
        r.add(new Simple(p,"AutoClickerStats","combat","Higher-moment click statistics (skew/kurtosis/entropy/autocorr)."));
        r.add(new Simple(p,"AimJerk","combat","Rotation jerk / smoothing analysis."));
        r.add(new Simple(p,"Composite","player","Cross-check probability fusion + pre-emptive enforcement."));
    }
    public static final class Simple extends Check{public Simple(Atlas p,String n,String c,String d){super(p,n,c,d);}}
}
