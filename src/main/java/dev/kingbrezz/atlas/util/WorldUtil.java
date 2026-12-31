package dev.kingbrezz.atlas.util;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.util.BoundingBox;

/** World queries — call ONLY from tick thread (Bukkit sync / Folia entity region). */
public final class WorldUtil {
    private WorldUtil() {}

    public static boolean groundAt(World w, double x, double y, double z) {
        BoundingBox feet = new BoundingBox(x - 0.3, y - 0.06, z - 0.3, x + 0.3, y, z + 0.3);
        for (int bx = (int) Math.floor(x - 0.3); bx <= (int) Math.floor(x + 0.3); bx++)
            for (int bz = (int) Math.floor(z - 0.3); bz <= (int) Math.floor(z + 0.3); bz++)
                for (int by = (int) Math.floor(y - 0.06); by <= (int) Math.floor(y); by++) {
                    Block b = w.getBlockAt(bx, by, bz);
                    if (b.getType().isPassable()) continue;
                    if (b.getBoundingBox().overlaps(feet)) return true;
                }
        return false;
    }

    public static boolean collides(World w, BoundingBox box) {
        for (int bx = (int) Math.floor(box.getMinX()); bx <= (int) Math.floor(box.getMaxX()); bx++)
            for (int by = (int) Math.floor(box.getMinY()); by <= (int) Math.floor(box.getMaxY()); by++)
                for (int bz = (int) Math.floor(box.getMinZ()); bz <= (int) Math.floor(box.getMaxZ()); bz++) {
                    Block b = w.getBlockAt(bx, by, bz);
                    if (b.getType().isPassable()) continue;
                    if (b.getBoundingBox().overlaps(box)) return true;
                }
        return false;
    }

    public static boolean liquidAt(World w, double x, double y, double z) {
        return w.getBlockAt((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)).isLiquid();
    }

    public static boolean climbableNear(World w, double x, double y, double z) {
        Block b = w.getBlockAt((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        Material m = b.getType();
        return Tag.CLIMBABLE.isTagged(m) || m == Material.SCAFFOLDING || m == Material.POWDER_SNOW
                || m == Material.COBWEB || m == Material.BUBBLE_COLUMN || m == Material.HONEY_BLOCK;
    }

    public static boolean losBlocked(World w, Location from, Location to) {
        double dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), dz = to.getZ() - from.getZ();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 0.1) return false;
        dx /= dist; dy /= dist; dz /= dist;
        for (double t = 0.2; t < dist; t += 0.2) {
            Block b = w.getBlockAt((int) Math.floor(from.getX() + dx * t),
                    (int) Math.floor(from.getY() + dy * t), (int) Math.floor(from.getZ() + dz * t));
            if (b.getType().isOccluding() && b.getBoundingBox().contains(
                    from.getX() + dx * t, from.getY() + dy * t, from.getZ() + dz * t)) return true;
        }
        return false;
    }
}
