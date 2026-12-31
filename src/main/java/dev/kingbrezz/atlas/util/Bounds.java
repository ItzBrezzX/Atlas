package dev.kingbrezz.atlas.util;

/** Pure AABB math — unit-testable, no Bukkit dependency. */
public final class Bounds {
    private Bounds() {}

    public static double distancePointBox(double px, double py, double pz,
                                          double minX, double minY, double minZ,
                                          double maxX, double maxY, double maxZ) {
        double dx = Math.max(Math.max(minX - px, 0), px - maxX);
        double dy = Math.max(Math.max(minY - py, 0), py - maxY);
        double dz = Math.max(Math.max(minZ - pz, 0), pz - maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Slab-method ray vs AABB. dir must be normalized. */
    public static boolean rayHits(double ox, double oy, double oz, double dx, double dy, double dz,
                                  double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
                                  double maxDist) {
        double tmin = 0, tmax = maxDist;
        double[] o = {ox, oy, oz}, d = {dx, dy, dz}, mn = {minX, minY, minZ}, mx = {maxX, maxY, maxZ};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-9) {
                if (o[i] < mn[i] || o[i] > mx[i]) return false;
            } else {
                double t1 = (mn[i] - o[i]) / d[i], t2 = (mx[i] - o[i]) / d[i];
                if (t1 > t2) { double t = t1; t1 = t2; t2 = t; }
                tmin = Math.max(tmin, t1); tmax = Math.min(tmax, t2);
                if (tmin > tmax) return false;
            }
        }
        return true;
    }

    public static double[] lookDir(double yaw, double pitch) {
        double y = -Math.sin(Math.toRadians(pitch));
        double xz = Math.cos(Math.toRadians(pitch));
        return new double[]{-xz * Math.sin(Math.toRadians(yaw)), y, xz * Math.cos(Math.toRadians(yaw))};
    }
}
