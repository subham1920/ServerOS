package net.serveros.modules.playergui.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.playergui.model.PlayerHubConfig;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 27-slot self-facing player statistics and information GUI.
 * <p>
 * Strictly private and self-facing: NEVER renders IP addresses, moderation records, or staff metadata.
 */
public class PlayerInfoGui {

    private final ServerOSPlugin plugin;
    private final PlayerHubIntegrationService integrationService;
    private Consumer<Player> backHandler;

    public PlayerInfoGui(ServerOSPlugin plugin, PlayerHubIntegrationService integrationService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.integrationService = Objects.requireNonNull(integrationService, "integrationService cannot be null");
    }

    public void init(Consumer<Player> backHandler) {
        this.backHandler = backHandler;
    }

    public void open(Player player) {
        if (player == null || !player.isOnline()) return;

        PlayerHubConfig config = PlayerHubConfig.loadFrom(plugin.getConfigurationService().getModuleConfig("player-gui"));
        Component title = plugin.getMessageService().parse(config.profileTitle());

        Gui gui = new Gui(title, 3);
        fillBorder(gui);

        // Slot 10: Vitals & Health
        ItemStack vitalsItem = new ItemStack(Material.REDSTONE);
        ItemMeta vitalsMeta = vitalsItem.getItemMeta();
        vitalsMeta.displayName(Component.text("Player Vitals", NamedTextColor.RED, TextDecoration.BOLD));
        List<Component> vitalsLore = new ArrayList<>();
        vitalsLore.add(Component.empty());

        double maxHealth = 20.0;
        try {
            var attr = player.getAttribute(Attribute.MAX_HEALTH);
            if (attr != null) {
                maxHealth = attr.getValue();
            }
        } catch (Throwable ignored) {}

        vitalsLore.add(Component.text("Health: ", NamedTextColor.GRAY)
                .append(Component.text(String.format("%.1f / %.1f", player.getHealth(), maxHealth), NamedTextColor.WHITE)));
        vitalsLore.add(Component.text("Hunger: ", NamedTextColor.GRAY)
                .append(Component.text(player.getFoodLevel() + " / 20", NamedTextColor.WHITE)));
        vitalsLore.add(Component.text("Gamemode: ", NamedTextColor.GRAY)
                .append(Component.text(player.getGameMode().name(), NamedTextColor.AQUA)));
        vitalsLore.add(Component.text("Flying: ", NamedTextColor.GRAY)
                .append(Component.text(player.isFlying() ? "Yes" : "No", player.isFlying() ? NamedTextColor.GREEN : NamedTextColor.RED)));
        vitalsMeta.lore(vitalsLore);
        vitalsItem.setItemMeta(vitalsMeta);
        gui.setButton(10, GuiButton.of(vitalsItem));

        // Slot 12: Playtime & Session
        ItemStack playtimeItem = new ItemStack(Material.CLOCK);
        ItemMeta playtimeMeta = playtimeItem.getItemMeta();
        playtimeMeta.displayName(Component.text("Playtime & History", NamedTextColor.GOLD, TextDecoration.BOLD));
        List<Component> playtimeLore = new ArrayList<>();
        playtimeLore.add(Component.empty());
        playtimeLore.add(Component.text("Total Playtime: ", NamedTextColor.GRAY)
                .append(Component.text(integrationService.getFormattedPlaytime(player), NamedTextColor.YELLOW)));

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        playtimeLore.add(Component.text("First Joined: ", NamedTextColor.GRAY)
                .append(Component.text(sdf.format(new Date(player.getFirstPlayed())), NamedTextColor.WHITE)));
        playtimeMeta.lore(playtimeLore);
        playtimeItem.setItemMeta(playtimeMeta);
        gui.setButton(12, GuiButton.of(playtimeItem));

        // Slot 14: Location & Network
        ItemStack locItem = new ItemStack(Material.COMPASS);
        ItemMeta locMeta = locItem.getItemMeta();
        locMeta.displayName(Component.text("Location & Network", NamedTextColor.AQUA, TextDecoration.BOLD));
        List<Component> locLore = new ArrayList<>();
        locLore.add(Component.empty());
        if (player.getWorld() != null) {
            locLore.add(Component.text("World: ", NamedTextColor.GRAY)
                    .append(Component.text(player.getWorld().getName(), NamedTextColor.WHITE)));
        }
        locLore.add(Component.text(String.format("Coordinates: %.1f, %.1f, %.1f",
                player.getLocation().getX(), player.getLocation().getY(), player.getLocation().getZ()), NamedTextColor.GRAY));
        locLore.add(Component.text("Ping: ", NamedTextColor.GRAY)
                .append(Component.text(player.getPing() + "ms", NamedTextColor.GREEN)));
        locMeta.lore(locLore);
        locItem.setItemMeta(locMeta);
        gui.setButton(14, GuiButton.of(locItem));

        // Slot 16: Rank & Economy
        ItemStack rankEcoItem = new ItemStack(Material.SUNFLOWER);
        ItemMeta rankEcoMeta = rankEcoItem.getItemMeta();
        rankEcoMeta.displayName(Component.text("Rank & Economy", NamedTextColor.YELLOW, TextDecoration.BOLD));
        List<Component> rankEcoLore = new ArrayList<>();
        rankEcoLore.add(Component.empty());

        integrationService.getEffectiveRank(player).thenAccept(rank -> {
            rankEcoLore.add(Component.text("Rank: ", NamedTextColor.GRAY).append(Component.text(rank.displayName())));
            integrationService.getVaultBalance(player).ifPresent(balance ->
                    rankEcoLore.add(Component.text("Balance: ", NamedTextColor.GRAY)
                            .append(Component.text("$" + String.format("%.2f", balance), NamedTextColor.GREEN))));
            rankEcoMeta.lore(rankEcoLore);
            rankEcoItem.setItemMeta(rankEcoMeta);
            gui.setButton(16, GuiButton.of(rankEcoItem));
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
