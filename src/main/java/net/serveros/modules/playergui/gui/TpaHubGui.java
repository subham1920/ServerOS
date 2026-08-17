package net.serveros.modules.playergui.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.serveros.ServerOSPlugin;
import net.serveros.api.module.ModuleState;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.playergui.model.PlayerHubConfig;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import net.serveros.modules.tpa.TpaModule;
import net.serveros.modules.tpa.gui.TpaIncomingRequestsGui;
import net.serveros.modules.tpa.gui.TpaOutgoingRequestsGui;
import net.serveros.modules.tpa.gui.TpaPlayerSelectionGui;
import net.serveros.modules.tpa.model.TpaType;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 27-slot TPA teleport request management hub.
 */
public class TpaHubGui {

    private final ServerOSPlugin plugin;
    private final PlayerHubIntegrationService integrationService;
    private Consumer<Player> backHandler;

    public TpaHubGui(ServerOSPlugin plugin, PlayerHubIntegrationService integrationService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.integrationService = Objects.requireNonNull(integrationService, "integrationService cannot be null");
    }

    public void init(Consumer<Player> backHandler) {
        this.backHandler = backHandler;
    }

    public void open(Player player) {
        if (player == null || !player.isOnline()) return;

        PlayerHubConfig config = PlayerHubConfig.loadFrom(plugin.getConfigurationService().getModuleConfig("player-gui"));
        Component title = plugin.getMessageService().parse(config.tpaHubTitle());

        Gui gui = new Gui(title, 3);
        fillBorder(gui);

        var optTpaMod = plugin.getModuleManager() != null ? plugin.getModuleManager().getModule("tpa") : java.util.Optional.empty();
        if (optTpaMod.isEmpty() || !(optTpaMod.get() instanceof TpaModule tpaMod) || tpaMod.getState() != ModuleState.ENABLED) {
            ItemStack disabled = new ItemStack(Material.STRUCTURE_VOID);
            ItemMeta meta = disabled.getItemMeta();
            meta.displayName(Component.text("TPA System Disabled", NamedTextColor.RED, TextDecoration.BOLD));
            disabled.setItemMeta(meta);
            gui.setButton(13, GuiButton.of(disabled));
            gui.open(player);
            return;
        }

        var tpaService = tpaMod.getTpaService();

        // Slot 10: Send TPA (Teleport To Player)
        ItemStack sendTpa = new ItemStack(Material.ENDER_PEARL);
        ItemMeta sendTpaMeta = sendTpa.getItemMeta();
        sendTpaMeta.displayName(Component.text("Teleport to Player (/tpa)", NamedTextColor.GREEN, TextDecoration.BOLD));
        sendTpaMeta.lore(List.of(
                Component.empty(),
                Component.text("Request to teleport to another player.", NamedTextColor.GRAY),
                Component.text("Click to select target player.", NamedTextColor.YELLOW)
        ));
        sendTpa.setItemMeta(sendTpaMeta);
        gui.setButton(10, GuiButton.of(sendTpa, ctx -> {
            playSound(player, config.soundClick());
            new TpaPlayerSelectionGui(plugin, tpaService).open(player, TpaType.TO_PLAYER, 0);
        }));

        // Slot 12: Send TPA-Here (Teleport Player To Me)
        ItemStack sendTpaHere = new ItemStack(Material.FEATHER);
        ItemMeta sendTpaHereMeta = sendTpaHere.getItemMeta();
        sendTpaHereMeta.displayName(Component.text("Request Player Here (/tpahere)", NamedTextColor.AQUA, TextDecoration.BOLD));
        sendTpaHereMeta.lore(List.of(
                Component.empty(),
                Component.text("Request another player to teleport to you.", NamedTextColor.GRAY),
                Component.text("Click to select target player.", NamedTextColor.YELLOW)
        ));
        sendTpaHere.setItemMeta(sendTpaHereMeta);
        gui.setButton(12, GuiButton.of(sendTpaHere, ctx -> {
            playSound(player, config.soundClick());
            new TpaPlayerSelectionGui(plugin, tpaService).open(player, TpaType.HERE, 0);
        }));

        // Slot 14: Incoming Requests
        int incomingCount = integrationService.getPendingIncomingTpaCount(player);
        ItemStack incItem = new ItemStack(Material.HOPPER);
        ItemMeta incMeta = incItem.getItemMeta();
        incMeta.displayName(Component.text("Incoming Requests", NamedTextColor.GOLD, TextDecoration.BOLD));
        List<Component> incLore = new ArrayList<>();
        incLore.add(Component.empty());
        incLore.add(Component.text("Pending: ", NamedTextColor.GRAY)
                .append(Component.text(incomingCount, incomingCount > 0 ? NamedTextColor.GREEN : NamedTextColor.WHITE)));
        incLore.add(Component.empty());
        incLore.add(Component.text("Click to view and accept/deny requests.", NamedTextColor.YELLOW));
        incMeta.lore(incLore);
        incItem.setItemMeta(incMeta);
        gui.setButton(14, GuiButton.of(incItem, ctx -> {
            playSound(player, config.soundClick());
            new TpaIncomingRequestsGui(plugin, tpaService).open(player, 0);
        }));

        // Slot 16: Outgoing Requests
        int outgoingCount = integrationService.getPendingOutgoingTpaCount(player);
        ItemStack outItem = new ItemStack(Material.DISPENSER);
        ItemMeta outMeta = outItem.getItemMeta();
        outMeta.displayName(Component.text("Outgoing Requests", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
        List<Component> outLore = new ArrayList<>();
        outLore.add(Component.empty());
        outLore.add(Component.text("Pending: ", NamedTextColor.GRAY)
                .append(Component.text(outgoingCount, outgoingCount > 0 ? NamedTextColor.YELLOW : NamedTextColor.WHITE)));
        outLore.add(Component.empty());
        outLore.add(Component.text("Click to view and cancel active requests.", NamedTextColor.YELLOW));
        outMeta.lore(outLore);
        outItem.setItemMeta(outMeta);
        gui.setButton(16, GuiButton.of(outItem, ctx -> {
            playSound(player, config.soundClick());
            new TpaOutgoingRequestsGui(plugin, tpaService).open(player, 0);
        }));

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
