package dev.kingbrezz.atlas;

import dev.kingbrezz.atlas.engine.Analytics;
import dev.kingbrezz.atlas.system.PunishmentManager;
import dev.kingbrezz.atlas.util.Util;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CoreTest {
    @Test void parse(){var c=PunishmentManager.parse("100:10 kick %player% x");assertNotNull(c);assertEquals(100,c.t);assertEquals(10,c.i);assertEquals("kick %player% x",c.action);assertNull(PunishmentManager.parse("bad"));}
    @Test void gcd(){assertEquals(6,Util.gcd(new long[]{12,18,24}));}
    @Test void stats(){double[] v=new double[40];java.util.Arrays.fill(v,50);var s=Analytics.Statistics.of(v);assertEquals(0,s.sd,1e-9);assertTrue(s.suspicious(16)||s.cps>12);}
    @Test void reach(){java.util.List<double[]> h=java.util.List.of(new double[]{1000,2,0,0,4,1,1});double d=Analytics.ReachPredictor.distance(1100,100,0,0,0,h);assertEquals(2.0,d,1e-6);}
}
