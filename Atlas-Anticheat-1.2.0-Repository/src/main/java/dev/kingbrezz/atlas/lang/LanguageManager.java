package dev.kingbrezz.atlas.lang;

import dev.kingbrezz.atlas.Atlas;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class LanguageManager {
    public static final String[] LANGS={"en","id","es","de","fr","pt","ru","zh","ja","tr","pl","vi"};
    private final Atlas plugin; private final MiniMessage mm=MiniMessage.miniMessage();
    public LanguageManager(Atlas p){plugin=p;}
    private FileConfiguration cfg(int i){File f=new File(plugin.getDataFolder(),"lang/messages_"+LANGS[i]+".yml");if(!f.exists()){try{plugin.saveResource("lang/messages_"+LANGS[i]+".yml",false);}catch(IllegalArgumentException ignored){}}return YamlConfiguration.loadConfiguration(f);}
    public int idx(Player p){if(p==null)return 0;String l=p.getLocale().toLowerCase().split("_")[0];for(int i=0;i<LANGS.length;i++)if(LANGS[i].equals(l))return i;return 0;}
    public String raw(String key,int i){String v=cfg(i).getString(key);if(v==null)v=cfg(0).getString(key,key);return v;}
    public String get(String key,Player p){return raw(key,idx(p));}
    public List<String> list(String key,Player p){int i=idx(p);List<String> l=cfg(i).getStringList(key);if(l.isEmpty())l=cfg(0).getStringList(key);return l;}
    public static String place(String s,Map<String,String> ph){if(s==null)return "";if(ph!=null)for(var e:ph.entrySet())s=s.replace("%"+e.getKey()+"%",e.getValue()==null?"":e.getValue());return s;}
    public String legacy(String minimessage){Component c=mm.deserialize(minimessage);return LegacyComponentSerializer.legacySection().serialize(c);}
    public String color(String s){return legacy(s);}
    public int count(){return LANGS.length;}
}
