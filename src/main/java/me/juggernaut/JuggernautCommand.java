package me.juggernaut;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

final class JuggernautCommand implements TabExecutor {

    private static final List<String> SUBCOMMANDS =
            List.of("select", "unselect", "start", "end", "status", "settings", "reload");

    private final JuggernautPlugin plugin;
    private final HuntManager hunt;
    private final SettingsMenu menu;

    JuggernautCommand(JuggernautPlugin plugin, HuntManager hunt, SettingsMenu menu) {
        this.plugin = plugin;
        this.hunt = hunt;
        this.menu = menu;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "select" -> {
                if (args.length < 2) {
                    send(sender, "&cUsage: /juggernaut select <player>");
                    return true;
                }
                Player player = Bukkit.getPlayerExact(args[1]);
                if (player == null) {
                    send(sender, "&cThat player is not online.");
                    return true;
                }
                hunt.select(player);
            }
            case "start" -> {
                if (!hunt.hasTarget()) {
                    send(sender, "&cNo one is selected. Use /juggernaut select <player> first.");
                } else if (hunt.isActive()) {
                    send(sender, "&cThe hunt is already active.");
                } else {
                    int duration = args.length > 1
                            ? Text.parseDuration(args[1])
                            : Math.max(1, plugin.getConfig().getInt("settings.duration-seconds", 7200));
                    if (duration < 0) {
                        send(sender, "&cInvalid time. Examples: 30m, 2h, 1h30m (max 7 days).");
                    } else {
                        hunt.start(duration);
                    }
                }
            }
            case "end" -> {
                if (!hunt.isActive()) {
                    send(sender, "&cThere is no active juggernaut hunt.");
                } else {
                    hunt.end("ended");
                }
            }
            case "unselect" -> {
                if (!hunt.hasTarget()) {
                    send(sender, "&cNo one is currently selected.");
                } else {
                    hunt.end("cleared");
                }
            }
            case "status" -> {
                if (!hunt.hasTarget()) {
                    send(sender, "&7No one is selected.");
                } else if (!hunt.isActive()) {
                    send(sender, "&e" + hunt.targetName() + " &7is selected. The hunt has not started.");
                } else {
                    send(sender, "&7Hunting &e" + hunt.targetName() + "&7, "
                            + Text.time(hunt.secondsLeft()) + " left.");
                }
            }
            case "settings" -> {
                if (sender instanceof Player player) {
                    menu.open(player);
                } else {
                    send(sender, "&cOnly players can open the menu. Edit config.yml instead.");
                }
            }
            case "reload" -> {
                plugin.reloadConfig();
                hunt.refresh();
                send(sender, "&aJuggernaut config reloaded.");
            }
            default -> send(sender, "&eUsage: /juggernaut <select|unselect|start [time]|end|status|settings|reload>");
        }
        return true;
    }

    private void send(CommandSender sender, String text) {
        sender.sendMessage(Text.component(text));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return matching(SUBCOMMANDS, args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("select")) {
            return null; // Bukkit suggests online player names
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("start")) {
            return matching(List.of("30m", "1h", "2h", "3h"), args[1]);
        }
        return List.of();
    }

    private List<String> matching(List<String> options, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.startsWith(prefix)).toList();
    }
}
