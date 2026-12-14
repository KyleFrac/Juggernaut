package me.juggernaut;

import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.Map;

final class SettingsMenu implements Listener {

    private static final int DURATION_SLOT = 4;

    private record Toggle(String key, String name, Material icon) {
    }

    private static final Map<Integer, Toggle> TOGGLES = Map.of(
            10, new Toggle("glow", "Glowing", Material.GLOWSTONE_DUST),
            11, new Toggle("bossbar", "Boss bar", Material.DRAGON_HEAD),
            12, new Toggle("tracker", "Action bar tracker", Material.COMPASS),
            13, new Toggle("show-distance", "Show distance", Material.SPYGLASS),
            14, new Toggle("show-direction", "Show direction", Material.MAP),
            15, new Toggle("relative-arrow", "Arrow instead of N/E/S/W", Material.ARROW),
            16, new Toggle("sounds", "Sounds", Material.NOTE_BLOCK),
            22, new Toggle("announce-mace", "Announce Mace pickup", Material.MACE));

    private static final int COLOR_SLOT = 20;
    private static final int STYLE_SLOT = 24;

    private static final class Holder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final JuggernautPlugin plugin;
    private final HuntManager hunt;

    SettingsMenu(JuggernautPlugin plugin, HuntManager hunt) {
        this.plugin = plugin;
        this.hunt = hunt;
    }

    void open(Player player) {
        Holder holder = new Holder();
        holder.inventory = Bukkit.createInventory(holder, 27, Text.component("&4&lJuggernaut Settings"));
        draw(holder.inventory);
        player.openInventory(holder.inventory);
    }

    private void draw(Inventory inventory) {
        int duration = plugin.getConfig().getInt("settings.duration-seconds", 7200);
        inventory.setItem(DURATION_SLOT, item(Material.CLOCK, "&eHunt length: &f" + Text.time(duration),
                "&7Left click: +10 minutes", "&7Right click: -10 minutes",
                "&7Shift click: 1 minute steps", "&8Applies to the next hunt"));

        TOGGLES.forEach((slot, toggle) -> {
            boolean on = plugin.getConfig().getBoolean("settings." + toggle.key());
            inventory.setItem(slot, item(toggle.icon(),
                    (on ? "&a" : "&c") + toggle.name() + ": " + (on ? "ON" : "OFF"), "&7Click to toggle"));
        });

        inventory.setItem(COLOR_SLOT, item(Material.RED_DYE, "&eBoss bar colour: &f"
                + plugin.getConfig().getString("settings.bossbar-color"), "&7Click to change"));
        inventory.setItem(STYLE_SLOT, item(Material.PAPER, "&eBoss bar style: &f"
                + plugin.getConfig().getString("settings.bossbar-style"), "&7Click to change"));
    }

    private ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Text.component(name).decoration(TextDecoration.ITALIC, false));
        meta.lore(Arrays.stream(lore)
                .map(line -> Text.component(line).decoration(TextDecoration.ITALIC, false))
                .toList());
        stack.setItemMeta(meta);
        return stack;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || !player.hasPermission("juggernaut.admin")) {
            return;
        }
        // Ignore the second event of a double click and clicks in the player's own inventory
        int slot = event.getRawSlot();
        if (!event.isLeftClick() && !event.isRightClick()) {
            return;
        }

        if (slot == DURATION_SLOT) {
            int step = event.isShiftClick() ? 60 : 600;
            int duration = plugin.getConfig().getInt("settings.duration-seconds", 7200);
            duration += event.isRightClick() ? -step : step;
            plugin.getConfig().set("settings.duration-seconds", Math.max(60, Math.min(604800, duration)));
        } else if (TOGGLES.containsKey(slot)) {
            String path = "settings." + TOGGLES.get(slot).key();
            plugin.getConfig().set(path, !plugin.getConfig().getBoolean(path));
        } else if (slot == COLOR_SLOT) {
            cycle("settings.bossbar-color", BarColor.values());
        } else if (slot == STYLE_SLOT) {
            cycle("settings.bossbar-style", BarStyle.values());
        } else {
            return;
        }

        plugin.saveConfig();
        draw(event.getInventory());
        hunt.refresh();
    }

    private void cycle(String path, Enum<?>[] values) {
        String current = plugin.getConfig().getString(path, "");
        int next = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i].name().equalsIgnoreCase(current)) {
                next = (i + 1) % values.length;
            }
        }
        plugin.getConfig().set(path, values[next].name());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof Holder) {
            event.setCancelled(true);
        }
    }
}
