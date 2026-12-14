package me.juggernaut;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class JuggernautPlugin extends JavaPlugin {

    private HuntManager hunt;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        hunt = new HuntManager(this);
        SettingsMenu menu = new SettingsMenu(this, hunt);

        JuggernautCommand executor = new JuggernautCommand(this, hunt, menu);
        PluginCommand command = getCommand("juggernaut");
        command.setExecutor(executor);
        command.setTabCompleter(executor);

        getServer().getPluginManager().registerEvents(hunt, this);
        getServer().getPluginManager().registerEvents(menu, this);
        getServer().getScheduler().runTaskTimer(this, hunt::tick, 20L, 20L);
    }

    @Override
    public void onDisable() {
        if (hunt != null) {
            hunt.shutdown();
        }
    }
}
