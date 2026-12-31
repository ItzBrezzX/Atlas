package dev.kingbrezz.atlas.check;

import dev.kingbrezz.atlas.AtlasPlugin;
import dev.kingbrezz.atlas.checks.CombatChecks;
import dev.kingbrezz.atlas.checks.MovementChecks;
import dev.kingbrezz.atlas.checks.PlayerChecks;
import dev.kingbrezz.atlas.checks.WorldChecks;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CheckManager {
    private final Map<String, Check> byName = new LinkedHashMap<>();
    private final List<Check> all = new ArrayList<>();

    public CheckManager(AtlasPlugin plugin) {
        CombatChecks.register(plugin, this);
        MovementChecks.register(plugin, this);
        PlayerChecks.register(plugin, this);
        WorldChecks.register(plugin, this);
        reload();
    }
    public void add(Check c) { byName.put(c.name, c); all.add(c); }
    public void reload() { all.forEach(Check::reload); }
    public Check byName(String n) { return byName.get(n); }
    public List<Check> all() { return all; }
    public int count() { return all.size(); }
}
