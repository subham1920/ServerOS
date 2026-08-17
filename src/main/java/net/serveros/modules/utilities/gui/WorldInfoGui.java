package net.serveros.modules.utilities.gui;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.utilities.service.WorldInfoService;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 27-slot GUI inspecting world metadata, dimensions, and secure seed inspection.
 */
public class WorldInfoGui {

    private final ServerOSPlugin plugin;
    private final WorldInfoService worldInfoService;
    private Consumer<Player> backHandler;

    public WorldInfoGui(ServerOSPlugin plugin, WorldInfoService worldInfoService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.worldInfoService = Objects.requireNonNull(worldInfoService, "worldInfoService cannot be null");
    }

    public void init(Consumer<Player> backHandler) {
        this.backHandler = backHandler;
    }

    public void open(Player player, World world) {
        World targetWorld = (world != null) ? world : player.getWorld();
        boolean canViewSeed = player.hasPermission("serveros.utilities.world.seed");
        WorldInfoService.WorldMetadata meta = worldInfoService.getWorldMetadata(targetWorld, canViewSeed);

        Gui gui = new Gui(plugin.getMessageService().parse("<gradient:#00c6ff:#0072ff><bold>World Overview: " + meta.name() + "</bold></gradient>"), 3);

        ItemStack border = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta borderMeta = border.getItemMeta();
        if (borderMeta != null) {
            borderMeta.displayName(Component.empty());
            border.setItemMeta(borderMeta);
        }
        for (int i = 0; i < 27; i++) {
            gui.setButton(i, GuiButton.of(border));
        }

        // Slot 10: Environment
        ItemStack envItem = new ItemStack(Material.GRASS_BLOCK);
        ItemMeta envMeta = envItem.getItemMeta();
        if (envMeta != null) {
            envMeta.displayName(plugin.getMessageService().parse("<green><bold>Environment & Identity</bold></green>"));
            envMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Name: <white>" + meta.name() + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>Dimension: <yellow>" + meta.environment() + "</yellow></gray>"),
                    plugin.getMessageService().parse("<gray>UUID: <dark_gray>" + meta.uuid() + "</dark_gray></gray>")
            ));
            envItem.setItemMeta(envMeta);
        }
        gui.setButton(10, GuiButton.of(envItem));

        // Slot 12: Difficulty & Rules
        ItemStack diffItem = new ItemStack(Material.IRON_SWORD);
        ItemMeta diffMeta = diffItem.getItemMeta();
        if (diffMeta != null) {
            diffMeta.displayName(plugin.getMessageService().parse("<yellow><bold>Difficulty Setting</bold></yellow>"));
            diffMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Difficulty: <gold><bold>" + meta.difficulty() + "</bold></gold></gray>")
            ));
            diffItem.setItemMeta(diffMeta);
        }
        gui.setButton(12, GuiButton.of(diffItem));

        // Slot 14: Time & Weather
        ItemStack twItem = new ItemStack(Material.CLOCK);
        ItemMeta twMeta = twItem.getItemMeta();
        if (twMeta != null) {
            twMeta.displayName(plugin.getMessageService().parse("<aqua><bold>Time & Weather</bold></aqua>"));
            twMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Time Ticks: <yellow>" + meta.timeTicks() + "</yellow></gray>"),
                    plugin.getMessageService().parse("<gray>Weather: <white>" + meta.weather() + "</white></gray>")
            ));
            twItem.setItemMeta(twMeta);
        }
        gui.setButton(14, GuiButton.of(twItem));

        // Slot 16: Chunks & Entities
        ItemStack countItem = new ItemStack(Material.ENDER_EYE);
        ItemMeta countMeta = countItem.getItemMeta();
        if (countMeta != null) {
            countMeta.displayName(plugin.getMessageService().parse("<light_purple><bold>Entities & Chunks</bold></light_purple>"));
            countMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Loaded Chunks: <yellow>" + meta.loadedChunks() + "</yellow></gray>"),
                    plugin.getMessageService().parse("<gray>Active Entities: <yellow>" + meta.entityCount() + "</yellow></gray>")
            ));
            countItem.setItemMeta(countMeta);
        }
        gui.setButton(16, GuiButton.of(countItem));

        // Slot 20: Spawn Location
        ItemStack spawnItem = new ItemStack(Material.COMPASS);
        ItemMeta spMeta = spawnItem.getItemMeta();
        if (spMeta != null) {
            spMeta.displayName(plugin.getMessageService().parse("<gold><bold>World Spawn Point</bold></gold>"));
            spMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>X: <white>" + String.format("%.1f", meta.spawnLocation().getX()) + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>Y: <white>" + String.format("%.1f", meta.spawnLocation().getY()) + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>Z: <white>" + String.format("%.1f", meta.spawnLocation().getZ()) + "</white></gray>")
            ));
            spawnItem.setItemMeta(spMeta);
        }
        gui.setButton(20, GuiButton.of(spawnItem));

        // Slot 24: World Seed
        ItemStack seedItem = new ItemStack(Material.WHEAT_SEEDS);
        ItemMeta seedMeta = seedItem.getItemMeta();
        if (seedMeta != null) {
            seedMeta.displayName(plugin.getMessageService().parse("<yellow><bold>World Seed</bold></yellow>"));
            seedMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Seed: " + (canViewSeed ? "<green>" + meta.seedString() + "</green>" : "<red>Protected (Missing Permission)</red>") + "</gray>")
            ));
            seedItem.setItemMeta(seedMeta);
        }
        gui.setButton(24, GuiButton.of(seedItem));

        // Slot 22: Back Button
        ItemStack backItem = new ItemStack(Material.ARROW);
        ItemMeta backMeta = backItem.getItemMeta();
        if (backMeta != null) {
            backMeta.displayName(plugin.getMessageService().parse("<red>« Back to Utilities</red>"));
            backItem.setItemMeta(backMeta);
        }
        gui.setButton(22, GuiButton.of(backItem, ctx -> {
            if (backHandler != null) {
                backHandler.accept(ctx.player());
            } else {
                ctx.player().closeInventory();
            }
        }));

        gui.open(player);
    }
}
