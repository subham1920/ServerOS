package net.serveros.modules.playergui.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.serveros.ServerOSPlugin;
import net.serveros.api.module.ModuleState;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.playergui.model.PlayerHubConfig;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 27-slot server overview GUI showing public platform stats, performance, and versioning.
 */
public class ServerInfoGui {

    private final ServerOSPlugin plugin;
    private Consumer<Player> backHandler;

    public ServerInfoGui(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public void init(Consumer<Player> backHandler) {
        this.backHandler = backHandler;
    }

    public void open(Player player) {
        if (player == null || !player.isOnline()) return;

        PlayerHubConfig config = PlayerHubConfig.loadFrom(plugin.getConfigurationService().getModuleConfig("player-gui"));
        Component title = plugin.getMessageService().parse(config.serverInfoTitle());

        Gui gui = new Gui(title, 3);
        fillBorder(gui);

        // Slot 10: Platform & Software
        ItemStack platformItem = new ItemStack(Material.BOOKSHELF);
        ItemMeta platformMeta = platformItem.getItemMeta();
        platformMeta.displayName(Component.text("Server Platform", NamedTextColor.GOLD, TextDecoration.BOLD));
        List<Component> platformLore = new ArrayList<>();
        platformLore.add(Component.empty());
        platformLore.add(Component.text("Software: ", NamedTextColor.GRAY)
                .append(Component.text("Paper 26.2 (Java 25)", NamedTextColor.WHITE)));
        platformLore.add(Component.text("ServerOS Version: ", NamedTextColor.GRAY)
                .append(Component.text("v" + plugin.getPluginMeta().getVersion(), NamedTextColor.AQUA)));
        platformMeta.lore(platformLore);
        platformItem.setItemMeta(platformMeta);
        gui.setButton(10, GuiButton.of(platformItem));

        // Slot 12: Performance & Health
        ItemStack perfItem = new ItemStack(Material.REPEATER);
        ItemMeta perfMeta = perfItem.getItemMeta();
        perfMeta.displayName(Component.text("Server Performance", NamedTextColor.GREEN, TextDecoration.BOLD));
        List<Component> perfLore = new ArrayList<>();
        perfLore.add(Component.empty());

        double tps = 20.0;
        try {
            double[] recentTps = Bukkit.getTPS();
            if (recentTps != null && recentTps.length > 0) {
                tps = Math.min(20.0, recentTps[0]);
            }
        } catch (Throwable ignored) {
            // Headless mock fallback
        }
        perfLore.add(Component.text("Current TPS: ", NamedTextColor.GRAY)
                .append(Component.text(String.format("%.2f", tps), tps >= 19.0 ? NamedTextColor.GREEN : NamedTextColor.YELLOW)));

        long freeMem = Runtime.getRuntime().freeMemory() / (1024 * 1024);
        long totalMem = Runtime.getRuntime().totalMemory() / (1024 * 1024);
        perfLore.add(Component.text("JVM Memory: ", NamedTextColor.GRAY)
                .append(Component.text((totalMem - freeMem) + "MB / " + totalMem + "MB", NamedTextColor.WHITE)));
        perfMeta.lore(perfLore);
        perfItem.setItemMeta(perfMeta);
        gui.setButton(12, GuiButton.of(perfItem));

        // Slot 14: Population & Worlds
        ItemStack popItem = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta popMeta = popItem.getItemMeta();
        popMeta.displayName(Component.text("Server Population", NamedTextColor.AQUA, TextDecoration.BOLD));
        List<Component> popLore = new ArrayList<>();
        popLore.add(Component.empty());
        popLore.add(Component.text("Online Players: ", NamedTextColor.GRAY)
                .append(Component.text(Bukkit.getOnlinePlayers().size() + " / " + Bukkit.getMaxPlayers(), NamedTextColor.WHITE)));
        popLore.add(Component.text("Loaded Worlds: ", NamedTextColor.GRAY)
                .append(Component.text(Bukkit.getWorlds().size(), NamedTextColor.WHITE)));
        popMeta.lore(popLore);
        popItem.setItemMeta(popMeta);
        gui.setButton(14, GuiButton.of(popItem));

        // Slot 16: Active Modules
        ItemStack modItem = new ItemStack(Material.COMMAND_BLOCK);
        ItemMeta modMeta = modItem.getItemMeta();
        modMeta.displayName(Component.text("Active ServerOS Modules", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
        List<Component> modLore = new ArrayList<>();
        modLore.add(Component.empty());
        if (plugin.getModuleManager() != null) {
            var modules = plugin.getModuleManager().getModules();
            long enabledCount = modules.stream().filter(m -> m.getState() == ModuleState.ENABLED).count();
            modLore.add(Component.text("Active Modules: ", NamedTextColor.GRAY)
                    .append(Component.text(enabledCount + " / " + modules.size(), NamedTextColor.WHITE)));
        }
        modMeta.lore(modLore);
        modItem.setItemMeta(modMeta);
        gui.setButton(16, GuiButton.of(modItem));

        // Slot 22: Back Button
        ItemStack backItem = new ItemStack(Material.ARROW);
        ItemMeta backMeta = backItem.getItemMeta();
        backMeta.displayName(Component.text("Back to Hub", NamedTextColor.YELLOW, TextDecoration.BOLD));
        List<Component> backLore = List.of(Component.text("Click to return to the main menu.", NamedTextColor.GRAY));
        backMeta.lore(backLore);
        backItem.setItemMeta(backMeta);

        gui.setButton(22, GuiButton.of(backItem, ctx -> {
            playSound(player, config.soundBack());
            if (backHandler != null) {
                backHandler.accept(player);
            } else {
                player.closeInventory();
            }
        }));

        playSound(player, config.soundOpen());
        gui.open(player);
    }

    private void fillBorder(Gui gui) {
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        meta.displayName(Component.empty());
        pane.setItemMeta(meta);
        gui.fillBorder(GuiButton.of(pane));
    }

    private void playSound(Player player, String soundName) {
        if (player == null || soundName == null || soundName.isBlank()) return;
        try {
            org.bukkit.Sound sound = org.bukkit.Sound.valueOf(soundName);
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        } catch (Throwable ignored) {
            // Headless mock test safety
        }
    }
}
