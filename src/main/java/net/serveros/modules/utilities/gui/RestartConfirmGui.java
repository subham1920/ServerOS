package net.serveros.modules.utilities.gui;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.utilities.model.RestartTask;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import net.serveros.modules.utilities.service.ServerLifecycleService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 27-slot modal GUI for scheduling and cancelling server restarts and shutdowns.
 */
public class RestartConfirmGui {

    private final ServerOSPlugin plugin;
    private final ServerLifecycleService lifecycleService;
    private Consumer<Player> backHandler;

    public RestartConfirmGui(ServerOSPlugin plugin, ServerLifecycleService lifecycleService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.lifecycleService = Objects.requireNonNull(lifecycleService, "lifecycleService cannot be null");
    }

    public void init(Consumer<Player> backHandler) {
        this.backHandler = backHandler;
    }

    public void open(Player player) {
        ConfigFile cfgFile = (plugin.getConfigurationService() != null) ? plugin.getConfigurationService().getModuleConfig("server-utilities") : null;
        ServerUtilityConfig config = ServerUtilityConfig.loadFrom(cfgFile);
        RestartTask active = lifecycleService.getActiveTask();

        Gui gui = new Gui(plugin.getMessageService().parse("<gradient:#ff416c:#ff4b2b><bold>Server Lifecycle Manager</bold></gradient>"), 3);

        ItemStack border = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta borderMeta = border.getItemMeta();
        if (borderMeta != null) {
            borderMeta.displayName(Component.empty());
            border.setItemMeta(borderMeta);
        }
        for (int i = 0; i < 27; i++) {
            gui.setButton(i, GuiButton.of(border));
        }

        if (active != null) {
            // Cancel Button (Slot 13)
            ItemStack cancelItem = new ItemStack(Material.BARRIER);
            ItemMeta cMeta = cancelItem.getItemMeta();
            if (cMeta != null) {
                cMeta.displayName(plugin.getMessageService().parse("<red><bold>✖ Cancel " + (active.isRestart() ? "Restart" : "Shutdown") + "</bold></red>"));
                cMeta.lore(List.of(
                        plugin.getMessageService().parse("<gray>Initiated By: <yellow>" + active.initiatorName() + "</yellow></gray>"),
                        plugin.getMessageService().parse("<gray>Remaining: <yellow>" + active.getRemainingSeconds() + "s</yellow></gray>"),
                        Component.empty(),
                        plugin.getMessageService().parse("<red>▶ Click to cancel countdown</red>")
                ));
                cancelItem.setItemMeta(cMeta);
            }
            gui.setButton(13, GuiButton.of(cancelItem, ctx -> {
                lifecycleService.cancel(ctx.player(), config);
                open(ctx.player());
            }));
        } else {
            // Schedule Restart Presets
            gui.setButton(10, createScheduleButton(Material.CLOCK, "Restart in 10s", 10, true, config));
            gui.setButton(11, createScheduleButton(Material.CLOCK, "Restart in 30s", 30, true, config));
            gui.setButton(12, createScheduleButton(Material.COMPASS, "Restart in 60s", 60, true, config));
            gui.setButton(14, createScheduleButton(Material.REDSTONE_BLOCK, "Shutdown in 60s", 60, false, config));
        }

        // Back Button (Slot 22)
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

    private GuiButton createScheduleButton(Material mat, String name, int delaySeconds, boolean isRestart, ServerUtilityConfig config) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMessageService().parse("<gold><bold>" + name + "</bold></gold>"));
            meta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Type: <white>" + (isRestart ? "Restart" : "Shutdown") + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>Delay: <yellow>" + delaySeconds + " seconds</yellow></gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Click to initiate countdown</yellow>")
            ));
            item.setItemMeta(meta);
        }

        return GuiButton.of(item, ctx -> {
            lifecycleService.schedule(delaySeconds, "Admin initiated", ctx.player(), isRestart, config);
            open(ctx.player());
        });
    }
}
