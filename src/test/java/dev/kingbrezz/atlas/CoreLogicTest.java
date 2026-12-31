package dev.kingbrezz.atlas;

import dev.kingbrezz.atlas.engine.PunishmentEngine;
import dev.kingbrezz.atlas.util.Bounds;
import dev.kingbrezz.atlas.util.MathUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CoreLogicTest {
    @Test void punishmentParse() {
        PunishmentEngine.Cmd c = PunishmentEngine.parse("100:10 kick %player% cheats");
        assertNotNull(c); assertEquals(100, c.threshold); assertEquals(10, c.interval);
        assertEquals("kick %player% cheats", c.action);
        assertEquals(0, PunishmentEngine.parse("420:0 [alert]").interval);
        assertNull(PunishmentEngine.parse("garbage"));
    }
    @Test void gcd() {
        assertEquals(6, MathUtil.gcd(new long[]{12, 18, 24}));
        assertEquals(1, MathUtil.gcd(new long[]{7, 13}));
    }
    @Test void rayHitsBox() {
        assertTrue(Bounds.rayHits(0, 0, 0, 1, 0, 0, 2, -1, -1, 4, 1, 1, 10));
        assertFalse(Bounds.rayHits(0, 0, 0, 1, 0, 0, 2, 5, 5, 4, 6, 6, 10));
    }
    @Test void pointBoxDistance() {
        assertEquals(2.0, Bounds.distancePointBox(0, 0, 0, 2, 0, 0, 4, 1, 1), 1e-9);
        assertEquals(0.0, Bounds.distancePointBox(3, 0.5, 0.5, 2, 0, 0, 4, 1, 1), 1e-9);
    }
    @Test void constantClicksLowVariance() {
        double[] intervals = new double[40];
        java.util.Arrays.fill(intervals, 50.0);
        assertEquals(0.0, MathUtil.stdDev(intervals), 1e-9);
    }
}
