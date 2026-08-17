package net.serveros.modules.chat.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.model.ChatPreferences;
import net.serveros.modules.chat.service.ChatService;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/**
 * 36-slot administrative and personal chat settings GUI.
 */
public class ChatSettingsGui extends Gui {

    private final ServerOSPlugin plugin;
    private final ChatService chatService;

    public ChatSettingsGui(ServerOSPlugin plugin, ChatService chatService, Player player) {
        super(Component.text("Chat Settings", NamedTextColor.DARK_AQUA), 4);
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.chatService = Objects.requireNonNull(chatService, "chatService cannot be null");
        build(player);
    }

    public void refresh(Player player) {
        build(player);
    }

    private void build(Player player) {
        ChatConfig config = chatService.getConfig();
        ChatPreferences prefs = chatService.getPreferencesService().getPreferences(player.getUniqueId());

        // Background Filler
        ItemStack fillerItem = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        fillerItem.editMeta(m -> m.displayName(Component.empty()));
        GuiButton filler = GuiButton.of(fillerItem, ctx -> {});
        for (int i = 0; i < 36; i++) {
            setButton(i, filler);
        }

        // Slot 10: Active Channel Selector
        ChatChannel activeChannel = prefs.activeChannel();
        Material chanMat = activeChannel == ChatChannel.GLOBAL ? Material.BEACON : Material.COMPASS;
        ItemStack chanItem = new ItemStack(chanMat);
        chanItem.editMeta(meta -> {
            meta.displayName(Component.text("Active Channel: " + activeChannel.getDisplayName(), NamedTextColor.YELLOW));
            meta.lore(List.of(
                    Component.text("Current Channel: " + activeChannel.getDisplayName(), NamedTextColor.GRAY),
                    Component.text("Description: " + activeChannel.getDescription(), NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to toggle Global / Local", NamedTextColor.YELLOW)
            ));
        });
        setButton(10, GuiButton.of(chanItem, ctx -> {
            ChatChannel nextChannel = activeChannel == ChatChannel.GLOBAL ? ChatChannel.LOCAL : ChatChannel.GLOBAL;
            if (nextChannel == ChatChannel.LOCAL && !player.hasPermission("serveros.chat.local")) {
                plugin.getMessageService().send(player, "chat.channel.no-permission");
                return;
            }
            chatService.getChannelService().setActiveChannel(player, nextChannel);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            refresh(player);
        }));

        // Slot 12: Mention Notification Sound Toggle
        boolean sounds = prefs.mentionSoundsEnabled();
        Material soundMat = sounds ? Material.NOTE_BLOCK : Material.JUKEBOX;
        ItemStack soundItem = new ItemStack(soundMat);
        soundItem.editMeta(meta -> {
            meta.displayName(Component.text("Mention Sounds: " + (sounds ? "ENABLED" : "DISABLED"),
                    sounds ? NamedTextColor.GREEN : NamedTextColor.RED));
            meta.lore(List.of(
                    Component.text("Plays an audio chime when you are", NamedTextColor.GRAY),
                    Component.text("mentioned in chat with @" + player.getName() + ".", NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to toggle", NamedTextColor.YELLOW)
            ));
        });
        setButton(12, GuiButton.of(soundItem, ctx -> {
            chatService.getPreferencesService().setMentionSounds(player.getUniqueId(), !sounds);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            refresh(player);
        }));

        // Slot 14: Chat Format Live Preview
        ItemStack previewItem = new ItemStack(Material.WRITABLE_BOOK);
        previewItem.editMeta(meta -> {
            meta.displayName(Component.text("Chat Format Preview", NamedTextColor.YELLOW));
            meta.lore(List.of(
                    Component.text("Default: " + config.defaultFormat(), NamedTextColor.GRAY),
                    Component.text("Local: " + config.localChatFormat(), NamedTextColor.GRAY),
                    Component.text("Hover Enabled: " + config.hoverEnabled(), NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("Interactive display names support stats hover.", NamedTextColor.DARK_GRAY)
            ));
        });
        setButton(14, GuiButton.of(previewItem, ctx -> {}));

        // Slot 16: Ignored Players Info
        int ignoredCount = prefs.ignoredPlayers().size();
        ItemStack ignoreItem = new ItemStack(Material.BARRIER);
        ignoreItem.editMeta(meta -> {
            meta.displayName(Component.text("Ignored Players (" + ignoredCount + ")", NamedTextColor.YELLOW));
            meta.lore(List.of(
                    Component.text("Total Ignored: " + ignoredCount, NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("Use /ignore <player> to ignore.", NamedTextColor.GRAY),
                    Component.text("Use /unignore <player> to unignore.", NamedTextColor.GRAY),
                    Component.text("Use /ignorelist to view all.", NamedTextColor.GRAY)
            ));
        });
        setButton(16, GuiButton.of(ignoreItem, ctx -> {}));

        // Slot 20: Anti-Spam Status (Admin View)
        ItemStack spamItem = new ItemStack(Material.CLOCK);
        spamItem.editMeta(meta -> {
            meta.displayName(Component.text("Anti-Spam Status", NamedTextColor.YELLOW));
            meta.lore(List.of(
                    Component.text("Enabled: " + config.antiSpamEnabled(), NamedTextColor.GRAY),
                    Component.text("Min Interval: " + config.antiSpamMinIntervalMs() + "ms", NamedTextColor.GRAY),
                    Component.text("Block Repeated: " + config.antiSpamBlockRepeated(), NamedTextColor.GRAY),
                    Component.text("Caps Action: " + config.capsAction().getDisplayName(), NamedTextColor.GRAY),
                    Component.text("Max Length: " + config.messageMaxLength() + " chars", NamedTextColor.GRAY)
            ));
        });
        setButton(20, GuiButton.of(spamItem, ctx -> {}));

        // Slot 22: Clear Chat Button (Admin)
        if (player.hasPermission("serveros.chat.admin")) {
            ItemStack clearItem = new ItemStack(Material.TNT);
            clearItem.editMeta(meta -> {
                meta.displayName(Component.text("Clear Server Chat", NamedTextColor.RED));
                meta.lore(List.of(
                        Component.text("Clears chat history for all non-staff players.", NamedTextColor.GRAY),
                        Component.empty(),
                        Component.text("▶ Click to clear chat", NamedTextColor.RED)
                ));
            });
            setButton(22, GuiButton.of(clearItem, ctx -> {
                player.closeInventory();
                chatService.clearChat(player);
            }));
        }

        // Slot 31: Close Menu Button
        ItemStack closeItem = new ItemStack(Material.IRON_DOOR);
        closeItem.editMeta(meta -> meta.displayName(Component.text("Close Menu", NamedTextColor.RED)));
        setButton(31, GuiButton.of(closeItem, ctx -> player.closeInventory()));
    }
}
