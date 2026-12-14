package me.juggernaut;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.ChatColor;

final class Text {

    private Text() {
    }

    static Component component(String s) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(s);
    }

    static String legacy(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    static String time(int seconds) {
        return (seconds / 3600) + "h " + (seconds % 3600 / 60) + "m " + (seconds % 60) + "s";
    }

    /** Accepts 90m, 2h, 1h30m, 45s, or a plain number of minutes. Returns -1 if invalid. */
    static int parseDuration(String input) {
        String s = input.toLowerCase();
        if (s.matches("\\d{1,5}")) {
            s = s + "m";
        }
        if (!s.matches("(\\d{1,5}h)?(\\d{1,5}m)?(\\d{1,5}s)?") || s.isEmpty()) {
            return -1;
        }
        long total = 0;
        long number = 0;
        for (char c : s.toCharArray()) {
            if (Character.isDigit(c)) {
                number = number * 10 + (c - '0');
            } else {
                total += number * (c == 'h' ? 3600 : c == 'm' ? 60 : 1);
                number = 0;
            }
        }
        return total < 1 || total > 604800 ? -1 : (int) total;
    }
}
