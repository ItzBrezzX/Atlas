package dev.kingbrezz.atlas.system;

import dev.kingbrezz.atlas.Atlas;
import dev.kingbrezz.atlas.check.Check;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import java.util.ArrayList;
import java.util.List;

public final class Codex {
    private final Atlas plugin;
    public Codex(Atlas p){plugin=p;}
    public List<String> describe(String name){
        List<String> out=new ArrayList<>();
        ConfigurationSection s=plugin.config.codex().getConfigurationSection("checks."+name);
        Check c=plugin.registry.get(name);
        out.add("&e"+name+" &7("+(c!=null?c.category:"?")+")");
        out.add("&7"+(c!=null?c.description:""));
        if(s!=null){out.add("&7math: &f"+s.getString("math","heuristic"));out.add("&7detects: &f"+s.getString("detects",""));out.add("&7config: &fchecks."+ (c!=null?c.category:"") +"."+name.toLowerCase());}
        return out;
    }
    public List<String> list(){List<String> out=new ArrayList<>();for(Check c:plugin.registry.all())out.add((c.enabled()?"&a":"&c")+c.name+" &7("+c.category+")");return out;}
    /** Known cheat-client brand / payload signatures. */
    public void signature(Player p,String brand){
        String b=brand.toLowerCase();
        String[] sig={"wurst","meteor","impact","aristois","sigma","liquidbounce","rise","novoline","vape","drip","entropy","future","inertia","kamiblue","bleach","phobos","salhack","gamesense","exhibition","azura","tenacity","prestige","lumina","remix","orbit","vertex","celestial","astral","moon","phantom","hack"};
        for(String s:sig)if(b.contains(s)){Check c=plugin.registry.get("Brand");if(c!=null){var d=plugin.players.get(p);if(d!=null)c.flag(d,"signature:"+s);}return;}
        for(String rx:plugin.config.main().getStringList("client-brand.blocked-clients"))if(brand.matches(rx))plugin.scheduler.player(p,()->p.kickPlayer("Atlas: client not permitted"));
    }
}
