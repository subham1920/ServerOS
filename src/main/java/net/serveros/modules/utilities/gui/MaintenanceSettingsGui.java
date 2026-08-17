package net.serveros.modules.utilities.gui;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.utilities.model.MaintenanceState;
import net.serveros.modules.utilities.service.MaintenanceService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 27-slot GUI for managing server maintenance mode status and reasons.
 */
public class MaintenanceSettingsGui {

    private final ServerOSPlugin plugin;
    private final MaintenanceService maintenanceService;
    private Consumer<Player> backHandler;

    public MaintenanceSettingsGui(ServerOSPlugin plugin, MaintenanceService maintenanceService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.maintenanceService = Objects.requireNonNull(maintenanceService, "maintenanceService cannot be null");
    }

    public void init(Consumer<Player> backHandler) {
        this.backHandler = backHandler;
    }

    public void open(Player player) {
        MaintenanceState state = maintenanceService.getState();
        Gui gui = new Gui(plugin.getMessageService().parse("<gradient:#00c6ff:#0072ff><bold>Maintenance Mode Control</bold></gradient>"), 3);

        ItemStack border = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta borderMeta = border.getItemMeta();
        if (borderMeta != null) {
            borderMeta.displayName(Component.empty());
            border.setItemMeta(borderMeta);
        }
        for (int i = 0; i < 27; i++) {
            gui.setButton(i, GuiButton.of(border));
        }

        // Toggle Status (Slot 11)
        ItemStack toggleItem = new ItemStack(state.enabled() ? Material.RED_CONCRETE : Material.LIME_CONCRETE);
        ItemMeta toggleMeta = toggleItem.getItemMeta();
        if (toggleMeta != null) {
            toggleMeta.displayName(plugin.getMessageService().parse(
                    state.enabled() ? "<red><bold>Maintenance Mode: ACTIVE</bold></red>" : "<green><bold>Maintenance Mode: INACTIVE</bold></green>"
            ));
            toggleMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Status: " + (state.enabled() ? "<red>Enabled (Logins Blocked)</red>" : "<green>Disabled (Public Access)</green>") + "</gray>"),
                    plugin.getMessageService().parse("<gray>Reason: <white>" + state.reason() + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>Last Modified By: <yellow>" + state.actorName() + "</yellow></gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Click to toggle maintenance mode</yellow>")
            ));
            toggleItem.setItemMeta(toggleMeta);
        }
        gui.setButton(11, GuiButton.of(toggleItem, ctx -> {
            boolean next = !state.enabled();
            maintenanceService.setMaintenance(next, state.reason(), ctx.player()).thenRun(() -> {
                ctx.player().sendMessage(plugin.getMessageService().parse(
                        next ? "<red><bold>Server maintenance mode has been ENABLED.</bold></red>" : "<green><bold>Server maintenance mode has been DISABLED.</bold></green>"
                ));
                open(ctx.player());
            });
        }));

        // Preset Reasons (Slot 13, 15)
        gui.setButton(13, createReasonPresetButton(Material.WRITABLE_BOOK, "Scheduled system upgrades", player));
        gui.setButton(15, createReasonPresetButton(Material.ANVIL, "Emergency bug patching", player));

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

    private GuiButton createReasonPresetButton(Material mat, String reasonPreset, Player player) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMessageService().parse("<yellow><bold>Set Reason:</bold> " + reasonPreset + "</yellow>"));
            meta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Applies preset maintenance reason.</gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Click to apply reason</yellow>")
            ));
            item.setItemMeta(meta);
        }
        return GuiButton.of(item, ctx -> {
            MaintenanceState current = maintenanceService.getState();
            maintenanceService.setMaintenance(current.enabled(), reasonPreset, ctx.player()).thenRun(() -> {
                ctx.player().sendMessage(plugin.getMessageService().parse(
                        "<green>Updated maintenance reason to: <white>" + reasonPreset + "</white></green>"
                ));
                open(ctx.player());
            });
        });
    }
}
