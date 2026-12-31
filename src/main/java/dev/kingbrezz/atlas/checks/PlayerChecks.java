package dev.kingbrezz.atlas.checks;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.check.Check;
import dev.kingbrezz.atlas.check.CheckManager;

public final class PlayerChecks {
    public static void register(AtlasPlugin plugin, CheckManager m) {
        m.add(new Simple(plugin, "BadPacketsA", "player", "badpackets.a", "Impossible pitch (>90°)."));
        m.add(new Simple(plugin, "BadPacketsB", "player", "badpackets.b", "NaN / infinite / out-of-world coordinates (crash packets)."));
        m.add(new Simple(plugin, "BadPacketsC", "player", "badpackets.c", "Invalid held item slot."));
        m.add(new Simple(plugin, "BadPacketsD", "player", "badpackets.d", "Duplicate movement packet flood."));
        m.add(new Simple(plugin, "Crash", "player", "crash", "Malformed packet patterns intended to crash the server."));
        m.add(new Simple(plugin, "Post", "player", "post", "Rotation sent after the attack it should precede (packet order)."));
        m.add(new Simple(plugin, "Spam", "player", "spam", "Packet rate above the server-safe threshold."));
    }
    public static final class Simple extends Check {
        public Simple(AtlasPlugin p, String n, String cat, String key, String desc) { super(p, n, cat, key, desc); }
    }
}
