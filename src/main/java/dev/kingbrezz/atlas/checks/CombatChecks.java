package dev.kingbrezz.atlas.checks;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.check.CheckManager;

public final class CombatChecks {
    public static void register(AtlasPlugin plugin, CheckManager m) {
        m.add(new Simple(plugin, "Reach", "combat", "reach", "Validates attack distance with lag-compensated target history."));
        m.add(new Simple(plugin, "Hitbox", "combat", "hitbox", "Detects attacks outside the target's expanded hitbox."));
        m.add(new Simple(plugin, "KillauraA", "combat", "killaura.a", "Attack while using an item (eating, blocking, bow)."));
        m.add(new Simple(plugin, "KillauraB", "combat", "killaura.b", "Attack while a server-side inventory is open."));
        m.add(new Simple(plugin, "KillauraC", "combat", "killaura.c", "Attack without a preceding arm swing (no-swing aura)."));
        m.add(new Simple(plugin, "KillauraD", "combat", "killaura.d", "Multiple attacks within a single tick window (multi-aura)."));
        m.add(new Simple(plugin, "KillauraE", "combat", "killaura.e", "Attack far outside the player's look angle."));
        m.add(new Simple(plugin, "KillauraF", "combat", "killaura.f", "Attack through solid walls (line-of-sight)."));
        m.add(new Simple(plugin, "AimA", "combat", "aim.a", "Rotation GCD analysis — quantized robotic aim increments."));
        m.add(new Simple(plugin, "AimB", "combat", "aim.b", "Instant camera snaps onto a target right before an attack."));
        m.add(new Simple(plugin, "AimC", "combat", "aim.c", "Constant rotation deltas (aim-assist / triggerbot smoothing)."));
        m.add(new Simple(plugin, "AutoClickerA", "combat", "autoclicker.a", "Sustained click rate above the configured CPS ceiling."));
        m.add(new Simple(plugin, "AutoClickerB", "combat", "autoclicker.b", "Statistical click analysis: low variance / duplicate intervals."));
    }
    public static final class Simple extends Check {
        public Simple(AtlasPlugin p, String n, String cat, String key, String desc) { super(p, n, cat, key, desc); }
    }
}
