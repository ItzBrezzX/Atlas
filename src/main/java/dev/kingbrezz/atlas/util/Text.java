package dev.kingbrezz.atlas.util;

import net.md_5.bungee.api.ChatColor;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Text {
    private static final Pattern HEX = Pattern.compile("(?:<#([0-9a-fA-F]{6})>|&#([0-9a-fA-F]{6}))");
    private Text() {}

    public static String color(String s) {
        if (s == null) return "";
        Matcher m = HEX.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String hex = m.group(1) != null ? m.group(1) : m.group(2);
            m.appendReplacement(sb, ChatColor.of("#" + hex).toString());
        }
        m.appendTail(sb);
        return ChatColor.translateAlternateColorCodes('&', sb.toString());
    }

    public static String placeholders(String s, Map<String,String> ph) {
        if (s == null) return "";
        if (ph != null) for (Map.Entry<String,String> e : ph.entrySet())
            s = s.replace("%" + e.getKey() + "%", e.getValue() == null ? "" : e.getValue());
        return s;
    }

    public static String strip(String s) { return ChatColor.stripColor(color(s)); }
}
