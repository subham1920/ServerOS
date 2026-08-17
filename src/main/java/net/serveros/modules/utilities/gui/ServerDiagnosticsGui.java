package net.serveros.modules.utilities.gui;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.utilities.model.CheapDiagnosticsSnapshot;
import net.serveros.modules.utilities.model.ExpensiveDiagnosticsSnapshot;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import net.serveros.modules.utilities.service.DiagnosticsService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 36-slot GUI displaying cached cheap and expensive server performance diagnostics.
 */
public class ServerDiagnosticsGui {

    private final ServerOSPlugin plugin;
    private final DiagnosticsService diagnosticsService;
    private Consumer<Player> backHandler;

    public ServerDiagnosticsGui(ServerOSPlugin plugin, DiagnosticsService diagnosticsService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.diagnosticsService = Objects.requireNonNull(diagnosticsService, "diagnosticsService cannot be null");
    }

    public void init(Consumer<Player> backHandler) {
        this.backHandler = backHandler;
    }

    public void open(Player player, boolean forceExpensiveRefresh) {
        ConfigFile cfgFile = (plugin.getConfigurationService() != null) ? plugin.getConfigurationService().getModuleConfig("server-utilities") : null;
        ServerUtilityConfig config = ServerUtilityConfig.loadFrom(cfgFile);

        CheapDiagnosticsSnapshot cheap = diagnosticsService.getCheapSnapshot(config);
        ExpensiveDiagnosticsSnapshot exp = diagnosticsService.getExpensiveSnapshot(config, forceExpensiveRefresh);

        Gui gui = new Gui(plugin.getMessageService().parse("<gradient:#00c6ff:#0072ff><bold>Server Diagnostics</bold></gradient>"), 4);

        ItemStack border = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta borderMeta = border.getItemMeta();
        if (borderMeta != null) {
            borderMeta.displayName(Component.empty());
            border.setItemMeta(borderMeta);
        }
        for (int i = 0; i < 36; i++) {
            gui.setButton(i, GuiButton.of(border));
        }

        // Slot 10: Performance / TPS
        ItemStack tpsItem = new ItemStack(Material.CLOCK);
        ItemMeta tpsMeta = tpsItem.getItemMeta();
        if (tpsMeta != null) {
            tpsMeta.displayName(plugin.getMessageService().parse("<green><bold>Server Performance & TPS</bold></green>"));
            tpsMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>TPS (1m): <white>" + String.format("%.2f", cheap.tps1m()) + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>TPS (5m): <white>" + String.format("%.2f", cheap.tps5m()) + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>TPS (15m): <white>" + String.format("%.2f", cheap.tps15m()) + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>Average MSPT: <yellow>" + String.format("%.2f", cheap.mspt()) + " ms</yellow></gray>")
            ));
            tpsItem.setItemMeta(tpsMeta);
        }
        gui.setButton(10, GuiButton.of(tpsItem));

        // Slot 12: JVM Memory
        ItemStack memItem = new ItemStack(Material.COMPARATOR);
        ItemMeta memMeta = memItem.getItemMeta();
        if (memMeta != null) {
            memMeta.displayName(plugin.getMessageService().parse("<aqua><bold>JVM Memory Allocation</bold></aqua>"));
            memMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Used Memory: <yellow>" + cheap.usedMemoryMb() + " MB</yellow></gray>"),
                    plugin.getMessageService().parse("<gray>Total Allocated: <white>" + cheap.totalMemoryMb() + " MB</white></gray>"),
                    plugin.getMessageService().parse("<gray>Maximum Heap: <white>" + cheap.maxMemoryMb() + " MB</white></gray>")
            ));
            memItem.setItemMeta(memMeta);
        }
        gui.setButton(12, GuiButton.of(memItem));

        // Slot 14: CPU Cores
        ItemStack cpuItem = new ItemStack(Material.REDSTONE_TORCH);
        ItemMeta cpuMeta = cpuItem.getItemMeta();
        if (cpuMeta != null) {
            cpuMeta.displayName(plugin.getMessageService().parse("<gold><bold>Host & CPU Cores</bold></gold>"));
            cpuMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Available Cores: <white>" + cheap.cpuCores() + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>Java Runtime: <white>" + System.getProperty("java.version") + "</white></gray>")
            ));
            cpuItem.setItemMeta(cpuMeta);
        }
        gui.setButton(14, GuiButton.of(cpuItem));

        // Slot 16: Players
        ItemStack playerItem = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta pMeta = playerItem.getItemMeta();
        if (pMeta != null) {
            pMeta.displayName(plugin.getMessageService().parse("<light_purple><bold>Player Capacity</bold></light_purple>"));
            pMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Online Players: <yellow>" + cheap.onlinePlayers() + "</yellow> / <white>" + cheap.maxPlayers() + "</white></gray>")
            ));
            playerItem.setItemMeta(pMeta);
        }
        gui.setButton(16, GuiButton.of(playerItem));

        // Slot 20: Modules
        ItemStack modItem = new ItemStack(Material.BOOK);
        ItemMeta modMeta = modItem.getItemMeta();
        if (modMeta != null) {
            modMeta.displayName(plugin.getMessageService().parse("<yellow><bold>ServerOS Modules</bold></yellow>"));
            modMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Active Modules: <green>" + cheap.enabledModules() + "</green> / <white>" + cheap.totalModules() + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>Maintenance: " + (cheap.maintenanceActive() ? "<red><bold>ACTIVE</bold></red>" : "<green>Inactive</green>") + "</gray>")
            ));
            modItem.setItemMeta(modMeta);
        }
        gui.setButton(20, GuiButton.of(modItem));

        // Slot 22: Integrations & Storage
        ItemStack hookItem = new ItemStack(Material.CHEST);
        ItemMeta hookMeta = hookItem.getItemMeta();
        if (hookMeta != null) {
            hookMeta.displayName(plugin.getMessageService().parse("<yellow><bold>Storage & Hooks</bold></yellow>"));
            hookMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Storage Provider: <white>" + cheap.storageBackend() + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>LuckPerms: " + (cheap.luckPermsHooked() ? "<green>Hooked</green>" : "<dark_gray>Absent</dark_gray>") + "</gray>"),
                    plugin.getMessageService().parse("<gray>Vault: " + (cheap.vaultHooked() ? "<green>Hooked</green>" : "<dark_gray>Absent</dark_gray>") + "</gray>")
            ));
            hookItem.setItemMeta(hookMeta);
        }
        gui.setButton(22, GuiButton.of(hookItem));

        // Slot 24: World & Entity Counts (Expensive)
        ItemStack worldExpItem = new ItemStack(Material.GRASS_BLOCK);
        ItemMeta weMeta = worldExpItem.getItemMeta();
        if (weMeta != null) {
            weMeta.displayName(plugin.getMessageService().parse("<green><bold>World Chunks & Entities</bold></green>"));
            List<Component> lore = new ArrayList<>();
            lore.add(plugin.getMessageService().parse("<gray>Total Loaded Chunks: <yellow>" + exp.totalLoadedChunks() + "</yellow></gray>"));
            lore.add(plugin.getMessageService().parse("<gray>Total Entities: <yellow>" + exp.totalEntities() + "</yellow></gray>"));
            lore.add(Component.empty());
            for (Map.Entry<String, Integer> e : exp.perWorldChunks().entrySet()) {
                int ent = exp.perWorldEntities().getOrDefault(e.getKey(), 0);
                lore.add(plugin.getMessageService().parse("<gray>• <white>" + e.getKey() + "</white>: <yellow>" + e.getValue() + " chunks</yellow>, <yellow>" + ent + " entities</yellow></gray>"));
            }
            weMeta.lore(lore);
            worldExpItem.setItemMeta(weMeta);
        }
        gui.setButton(24, GuiButton.of(worldExpItem));

        // Slot 30: Force Refresh
        ItemStack refreshItem = new ItemStack(Material.FEATHER);
        ItemMeta rMeta = refreshItem.getItemMeta();
        if (rMeta != null) {
            rMeta.displayName(plugin.getMessageService().parse("<aqua><bold>⟳ Refresh Diagnostics</bold></aqua>"));
            rMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Forces a fresh scan of all world chunks and entities.</gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Click to refresh</yellow>")
            ));
            refreshItem.setItemMeta(rMeta);
        }
        gui.setButton(30, GuiButton.of(refreshItem, ctx -> open(ctx.player(), true)));

        // Slot 32: Back Button
        ItemStack backItem = new ItemStack(Material.ARROW);
        ItemMeta backMeta = backItem.getItemMeta();
        if (backMeta != null) {
            backMeta.displayName(plugin.getMessageService().parse("<red>« Back to Utilities</red>"));
            backItem.setItemMeta(backMeta);
        }
        gui.setButton(32, GuiButton.of(backItem, ctx -> {
            if (backHandler != null) {
                backHandler.accept(ctx.player());
            } else {
                ctx.player().closeInventory();
            }
        }));

        gui.open(player);
    }
}
