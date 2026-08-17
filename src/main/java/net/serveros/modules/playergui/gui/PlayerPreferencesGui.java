package net.serveros.modules.playergui.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.playergui.model.PlayerHubConfig;
import net.serveros.modules.playergui.service.PlayerPreferencesFacadeService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 36-slot player preferences configuration GUI.
 * Interacts cleanly with underlying module stores (Scoreboard, TPA, Chat) through the facade service.
 */
public class PlayerPreferencesGui {

    private final ServerOSPlugin plugin;
    private final PlayerPreferencesFacadeService preferencesFacade;
    private Consumer<Player> backHandler;

    public PlayerPreferencesGui(ServerOSPlugin plugin, PlayerPreferencesFacadeService preferencesFacade) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.preferencesFacade = Objects.requireNonNull(preferencesFacade, "preferencesFacade cannot be null");
    }

    public void init(Consumer<Player> backHandler) {
        this.backHandler = backHandler;
    }

    public void open(Player player) {
        if (player == null || !player.isOnline()) return;

        PlayerHubConfig config = PlayerHubConfig.loadFrom(plugin.getConfigurationService().getModuleConfig("player-gui"));
        Component title = plugin.getMessageService().parse(config.preferencesTitle());

        Gui gui = new Gui(title, 4);
        fillBorder(gui);

        // Slot 11: Scoreboard Toggle
        if (preferencesFacade.isScoreboardAvailable()) {
            boolean sbEnabled = preferencesFacade.isScoreboardEnabled(player);
            ItemStack sbItem = new ItemStack(sbEnabled ? Material.MAP : Material.ITEM_FRAME);
            ItemMeta sbMeta = sbItem.getItemMeta();
            sbMeta.displayName(Component.text("Sidebar Scoreboard", NamedTextColor.GOLD, TextDecoration.BOLD));
            List<Component> sbLore = new ArrayList<>();
            sbLore.add(Component.empty());
            sbLore.add(Component.text("Status: ", NamedTextColor.GRAY)
                    .append(sbEnabled ? Component.text("Enabled (Showing)", NamedTextColor.GREEN) : Component.text("Disabled (Hidden)", NamedTextColor.RED)));
            sbLore.add(Component.empty());
            sbLore.add(Component.text("Click to toggle visibility.", NamedTextColor.YELLOW));
            sbMeta.lore(sbLore);
            sbItem.setItemMeta(sbMeta);

            gui.setButton(11, GuiButton.of(sbItem, ctx -> {
                preferencesFacade.setScoreboardEnabled(player, !sbEnabled);
                playSound(player, config.soundToggle());
                open(player); // Refresh view
            }));
        } else {
            renderDisabled(gui, 11, "Scoreboard System");
        }

        // Slot 13: TPA Requests Toggle
        if (preferencesFacade.isTpaAvailable()) {
            boolean tpaEnabled = preferencesFacade.isTpaEnabled(player);
            ItemStack tpaItem = new ItemStack(Material.ENDER_PEARL);
            ItemMeta tpaMeta = tpaItem.getItemMeta();
            tpaMeta.displayName(Component.text("Teleport Requests (TPA)", NamedTextColor.AQUA, TextDecoration.BOLD));
            List<Component> tpaLore = new ArrayList<>();
            tpaLore.add(Component.empty());
            tpaLore.add(Component.text("Status: ", NamedTextColor.GRAY)
                    .append(tpaEnabled ? Component.text("Accepting Requests", NamedTextColor.GREEN) : Component.text("Blocking Requests", NamedTextColor.RED)));
            tpaLore.add(Component.empty());
            tpaLore.add(Component.text("Click to toggle incoming requests.", NamedTextColor.YELLOW));
            tpaMeta.lore(tpaLore);
            tpaItem.setItemMeta(tpaMeta);

            gui.setButton(13, GuiButton.of(tpaItem, ctx -> {
                preferencesFacade.setTpaEnabled(player, !tpaEnabled);
                playSound(player, config.soundToggle());
                open(player); // Refresh view
            }));
        } else {
            renderDisabled(gui, 13, "TPA System");
        }

        // Slot 15: Chat Mentions Audio Chime
        if (preferencesFacade.isChatAvailable()) {
            boolean mentionsEnabled = preferencesFacade.isMentionsSoundEnabled(player);
            ItemStack soundItem = new ItemStack(Material.NOTE_BLOCK);
            ItemMeta soundMeta = soundItem.getItemMeta();
            soundMeta.displayName(Component.text("Mention Audio Chimes", NamedTextColor.YELLOW, TextDecoration.BOLD));
            List<Component> soundLore = new ArrayList<>();
            soundLore.add(Component.empty());
            soundLore.add(Component.text("Status: ", NamedTextColor.GRAY)
                    .append(mentionsEnabled ? Component.text("Enabled (Sound ON)", NamedTextColor.GREEN) : Component.text("Muted (Sound OFF)", NamedTextColor.RED)));
            soundLore.add(Component.empty());
            soundLore.add(Component.text("Click to toggle mention chimes.", NamedTextColor.YELLOW));
            soundMeta.lore(soundLore);
            soundItem.setItemMeta(soundMeta);

            gui.setButton(15, GuiButton.of(soundItem, ctx -> {
                preferencesFacade.setMentionsSoundEnabled(player, !mentionsEnabled);
                playSound(player, config.soundToggle());
                open(player); // Refresh view
            }));
        } else {
            renderDisabled(gui, 15, "Chat Mentions");
        }

        // Slot 22: Active Chat Channel Selector
        if (preferencesFacade.isChatAvailable()) {
            ChatChannel currentChannel = preferencesFacade.getActiveChatChannel(player);
            ItemStack chanItem = new ItemStack(Material.OAK_SIGN);
            ItemMeta chanMeta = chanItem.getItemMeta();
            chanMeta.displayName(Component.text("Active Chat Channel", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
            List<Component> chanLore = new ArrayList<>();
            chanLore.add(Component.empty());
            chanLore.add(Component.text("Current Channel: ", NamedTextColor.GRAY)
                    .append(Component.text(currentChannel.name(), currentChannel == ChatChannel.GLOBAL ? NamedTextColor.AQUA : NamedTextColor.GOLD)));
            chanLore.add(Component.empty());
            chanLore.add(Component.text("Click to cycle channels (Global / Local).", NamedTextColor.YELLOW));
            chanMeta.lore(chanLore);
            chanItem.setItemMeta(chanMeta);

            gui.setButton(22, GuiButton.of(chanItem, ctx -> {
                preferencesFacade.cycleChatChannel(player);
                playSound(player, config.soundToggle());
                open(player); // Refresh view
            }));
        } else {
            renderDisabled(gui, 22, "Chat Channels");
        }

        // Slot 31: Back Button
        ItemStack backItem = new ItemStack(Material.ARROW);
        ItemMeta backMeta = backItem.getItemMeta();
        backMeta.displayName(Component.text("Back to Hub", NamedTextColor.YELLOW, TextDecoration.BOLD));
        List<Component> backLore = List.of(Component.text("Click to return to the main menu.", NamedTextColor.GRAY));
        backMeta.lore(backLore);
        backItem.setItemMeta(backMeta);

        gui.setButton(31, GuiButton.of(backItem, ctx -> {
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

    private void renderDisabled(Gui gui, int slot, String featureName) {
        ItemStack disabled = new ItemStack(Material.STRUCTURE_VOID);
        ItemMeta meta = disabled.getItemMeta();
        meta.displayName(Component.text(featureName, NamedTextColor.DARK_GRAY));
        meta.lore(List.of(Component.text("Feature currently unavailable.", NamedTextColor.RED)));
        disabled.setItemMeta(meta);
        gui.setButton(slot, GuiButton.of(disabled));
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
