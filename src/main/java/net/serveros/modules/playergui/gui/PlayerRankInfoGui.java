package net.serveros.modules.playergui.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.core.util.TextUtils;
import net.serveros.modules.playergui.model.PlayerHubConfig;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 27-slot player rank breakdown GUI.
 * <p>
 * Strictly read-only: displays effective rank, prefix, suffix, expiration, and metadata without editing capabilities.
 */
public class PlayerRankInfoGui {

    private final ServerOSPlugin plugin;
    private final PlayerHubIntegrationService integrationService;
    private Consumer<Player> backHandler;

    public PlayerRankInfoGui(ServerOSPlugin plugin, PlayerHubIntegrationService integrationService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.integrationService = Objects.requireNonNull(integrationService, "integrationService cannot be null");
    }

    public void init(Consumer<Player> backHandler) {
        this.backHandler = backHandler;
    }

    public void open(Player player) {
        if (player == null || !player.isOnline()) return;

        PlayerHubConfig config = PlayerHubConfig.loadFrom(plugin.getConfigurationService().getModuleConfig("player-gui"));
        Component title = plugin.getMessageService().parse(config.rankInfoTitle());

        Gui gui = new Gui(title, 3);
        fillBorder(gui);

        integrationService.getEffectiveRank(player).thenAccept(rank -> {
            // Slot 11: Current Rank Details
            ItemStack rankItem = new ItemStack(Material.NETHER_STAR);
            ItemMeta rankMeta = rankItem.getItemMeta();
            rankMeta.displayName(Component.text("Effective Rank", NamedTextColor.GOLD, TextDecoration.BOLD));
            List<Component> rankLore = new ArrayList<>();
            rankLore.add(Component.empty());
            rankLore.add(Component.text("Rank: ", NamedTextColor.GRAY).append(Component.text(rank.displayName(), NamedTextColor.WHITE)));
            rankLore.add(Component.text("Identifier: ", NamedTextColor.GRAY)
                    .append(Component.text(rank.primaryGroupId(), NamedTextColor.WHITE)));
            if (rank.prefix() != null && !rank.prefix().isBlank()) {
                rankLore.add(Component.text("Prefix: ", NamedTextColor.GRAY)
                        .append(plugin.getMessageService().parse(rank.prefix())));
            }
            if (rank.suffix() != null && !rank.suffix().isBlank()) {
                rankLore.add(Component.text("Suffix: ", NamedTextColor.GRAY)
                        .append(plugin.getMessageService().parse(rank.suffix())));
            }
            rankLore.add(Component.text("Weight: ", NamedTextColor.GRAY)
                    .append(Component.text(rank.weight(), NamedTextColor.YELLOW)));
            rankMeta.lore(rankLore);
            rankItem.setItemMeta(rankMeta);
            gui.setButton(11, GuiButton.of(rankItem));

            // Slot 13: Expiration / Duration
            ItemStack expireItem = new ItemStack(Material.CLOCK);
            ItemMeta expireMeta = expireItem.getItemMeta();
            expireMeta.displayName(Component.text("Rank Status & Expiry", NamedTextColor.YELLOW, TextDecoration.BOLD));
            List<Component> expireLore = new ArrayList<>();
            expireLore.add(Component.empty());
            if (rank.isPermanent()) {
                expireLore.add(Component.text("Status: ", NamedTextColor.GRAY)
                        .append(Component.text("Permanent", NamedTextColor.GREEN, TextDecoration.BOLD)));
            } else {
                expireLore.add(Component.text("Status: ", NamedTextColor.GRAY)
                        .append(Component.text("Temporary", NamedTextColor.GOLD)));
                long seconds = Math.max(0L, rank.getRemainingMillis() / 1000L);
                expireLore.add(Component.text("Time Remaining: ", NamedTextColor.GRAY)
                        .append(Component.text(TextUtils.formatDuration((int) seconds), NamedTextColor.AQUA)));
            }
            expireMeta.lore(expireLore);
            expireItem.setItemMeta(expireMeta);
            gui.setButton(13, GuiButton.of(expireItem));

            // Slot 15: Provider & Authority
            ItemStack inheritItem = new ItemStack(Material.BOOK);
            ItemMeta inheritMeta = inheritItem.getItemMeta();
            inheritMeta.displayName(Component.text("Rank Provider & Authority", NamedTextColor.AQUA, TextDecoration.BOLD));
            List<Component> inheritLore = new ArrayList<>();
            inheritLore.add(Component.empty());
            inheritLore.add(Component.text("Provider: ", NamedTextColor.GRAY)
                    .append(Component.text(rank.providerName(), NamedTextColor.WHITE)));
            inheritLore.add(Component.text("Weight / Priority: ", NamedTextColor.GRAY)
                    .append(Component.text(rank.weight(), NamedTextColor.YELLOW)));
            inheritMeta.lore(inheritLore);
            inheritItem.setItemMeta(inheritMeta);
            gui.setButton(15, GuiButton.of(inheritItem));
        });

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
