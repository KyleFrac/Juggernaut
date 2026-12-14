package me.juggernaut;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.UUID;

final class HuntManager implements Listener {

    private static final String[] COMPASS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private final JuggernautPlugin plugin;
    private final File dataFile;

    private UUID target;
    private boolean active;
    private boolean maceActive;
    private int secondsLeft;
    private int totalSeconds;
    private BossBar bar;

    HuntManager(JuggernautPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "data.yml");
        load();
    }

    boolean isActive() {
        return active;
    }

    boolean hasTarget() {
        return target != null;
    }

    int secondsLeft() {
        return secondsLeft;
    }

    String targetName() {
        if (target == null) {
            return "nobody";
        }
        OfflinePlayer player = Bukkit.getOfflinePlayer(target);
        return player.getName() == null ? "Unknown" : player.getName();
    }

    private boolean setting(String key) {
        return plugin.getConfig().getBoolean("settings." + key);
    }

    private String message(String key) {
        return plugin.getConfig().getString("messages." + key, "").replace("{player}", targetName());
    }

    private void broadcast(String text) {
        Bukkit.broadcast(Text.component(text));
    }

    private void sound(Sound sound) {
        if (!setting("sounds")) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(player.getLocation(), sound, 1f, 1f);
        }
    }

    void select(Player player) {
        removeGlow();
        removeBar();
        target = player.getUniqueId();
        active = false;
        secondsLeft = 0;
        applyGlow(player);
        broadcast(message("selected"));
        save();
    }

    void start(int duration) {
        active = true;
        maceActive = false;
        totalSeconds = duration;
        secondsLeft = duration;
        broadcast(message("start-title"));
        broadcast(message("start-info").replace("{duration}", Text.time(duration)));
        sound(Sound.ENTITY_ENDER_DRAGON_GROWL);
        refresh();
        save();
    }

    /** Ends the hunt and clears the selection. */
    void end(String messageKey) {
        String text = message(messageKey);
        clear();
        broadcast(text);
        save();
    }

    private void clear() {
        removeGlow();
        removeBar();
        target = null;
        active = false;
        secondsLeft = 0;
    }

    void tick() {
        if (target == null) {
            return;
        }
        if (active) {
            secondsLeft--;
            if (secondsLeft <= 0) {
                sound(Sound.UI_TOAST_CHALLENGE_COMPLETE);
                end("survived");
                return;
            }
            if (secondsLeft % 30 == 0) {
                save();
            }
        }
        refresh();
    }

    /** Redraws glow, boss bar and trackers. Also called after a settings change. */
    void refresh() {
        if (target == null) {
            return;
        }
        Player juggernaut = Bukkit.getPlayer(target);
        if (juggernaut != null) {
            if (setting("glow")) {
                applyGlow(juggernaut);
            } else {
                removeGlow();
            }
        }
        if (!active) {
            return;
        }
        updateBar();
        if (setting("tracker")) {
            for (Player hunter : Bukkit.getOnlinePlayers()) {
                if (!hunter.getUniqueId().equals(target)) {
                    hunter.sendActionBar(Text.component(trackerText(hunter, juggernaut)));
                }
            }
        }
    }

    private void applyGlow(Player player) {
        if (setting("glow")) {
            // Short and re-applied every second, so milk or relogging can't remove it
            // and it wears off by itself if the hunt ends while they are offline.
            player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 60, 0, false, false));
        }
    }

    private void removeGlow() {
        if (target == null) {
            return;
        }
        Player player = Bukkit.getPlayer(target);
        if (player != null) {
            player.removePotionEffect(PotionEffectType.GLOWING);
        }
    }

    private void updateBar() {
        if (!setting("bossbar")) {
            removeBar();
            return;
        }
        String title = Text.legacy(message("bossbar").replace("{time}", Text.time(secondsLeft)));
        if (bar == null) {
            bar = Bukkit.createBossBar(title, BarColor.RED, BarStyle.SOLID);
        }
        bar.setTitle(title);
        bar.setColor(enumSetting(BarColor.class, "bossbar-color", BarColor.RED));
        bar.setStyle(enumSetting(BarStyle.class, "bossbar-style", BarStyle.SOLID));
        bar.setProgress(Math.max(0.0, Math.min(1.0, (double) secondsLeft / totalSeconds)));
        for (Player player : Bukkit.getOnlinePlayers()) {
            bar.addPlayer(player);
        }
    }

    private <E extends Enum<E>> E enumSetting(Class<E> type, String key, E fallback) {
        String value = plugin.getConfig().getString("settings." + key, fallback.name());
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private void removeBar() {
        if (bar != null) {
            bar.removeAll();
            bar = null;
        }
    }

    private String trackerText(Player hunter, Player juggernaut) {
        if (juggernaut == null) {
            return message("tracker-offline");
        }
        if (!hunter.getWorld().equals(juggernaut.getWorld())) {
            return message("tracker-other-world");
        }
        Location from = hunter.getLocation();
        Location to = juggernaut.getLocation();
        String distance = "";
        String direction = "";
        if (setting("show-distance")) {
            distance = message("tracker-distance")
                    .replace("{distance}", String.valueOf(Math.round(from.distance(to))));
        }
        if (setting("show-direction")) {
            // 0 = north, 90 = east
            double degrees = Math.toDegrees(Math.atan2(to.getX() - from.getX(), from.getZ() - to.getZ()));
            String[] names = COMPASS;
            if (setting("relative-arrow")) {
                // Minecraft yaw 0 is south, so yaw + 180 is the compass heading
                degrees -= from.getYaw() + 180;
                names = ARROWS;
            }
            int index = (int) Math.floorMod(Math.round(degrees / 45.0), 8L);
            direction = message("tracker-direction").replace("{direction}", names[index]);
        }
        return message("tracker").replace("{distance}", distance).replace("{direction}", direction);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (!event.getEntity().getUniqueId().equals(target)) {
            return;
        }
        // Like the original script, a death counts even before the hunt is started.
        String text = message("death");
        maceActive = true;
        clear();
        broadcast(text);
        sound(Sound.ENTITY_WITHER_DEATH);
        save();
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!maceActive || !(event.getEntity() instanceof Player player)
                || event.getItem().getItemStack().getType() != Material.MACE) {
            return;
        }
        maceActive = false;
        if (setting("announce-mace")) {
            broadcast(plugin.getConfig().getString("messages.mace", "").replace("{player}", player.getName()));
        }
        save();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (bar != null) {
            bar.addPlayer(event.getPlayer());
        }
    }

    void shutdown() {
        save();
        removeBar();
    }

    private void load() {
        YamlConfiguration data = YamlConfiguration.loadConfiguration(dataFile);
        String id = data.getString("target");
        target = id == null ? null : UUID.fromString(id);
        active = data.getBoolean("active");
        maceActive = data.getBoolean("mace-active");
        secondsLeft = data.getInt("seconds-left");
        totalSeconds = Math.max(1, data.getInt("total-seconds", 7200));
    }

    private void save() {
        YamlConfiguration data = new YamlConfiguration();
        data.set("target", target == null ? null : target.toString());
        data.set("active", active);
        data.set("mace-active", maceActive);
        data.set("seconds-left", secondsLeft);
        data.set("total-seconds", totalSeconds);
        try {
            data.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save data.yml: " + e.getMessage());
        }
    }
}
