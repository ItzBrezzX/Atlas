package dev.kingbrezz.atlas.util;

public final class MathUtil {
    private MathUtil() {}
    public static long gcd(long a, long b) { a = Math.abs(a); b = Math.abs(b); while (b != 0) { long t = b; b = a % b; a = t; } return a; }
    public static long gcd(long[] v) { long g = 0; for (long x : v) { g = gcd(g, x); if (g == 1) return 1; } return g; }
    public static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
    public static double wrapDegrees(double d) { d %= 360.0; if (d >= 180.0) d -= 360.0; if (d < -180.0) d += 360.0; return d; }
    public static double stdDev(double[] v) {
        if (v.length == 0) return 0;
        double mean = 0; for (double x : v) mean += x; mean /= v.length;
        double var = 0; for (double x : v) var += (x - mean) * (x - mean);
        return Math.sqrt(var / v.length);
    }
}
