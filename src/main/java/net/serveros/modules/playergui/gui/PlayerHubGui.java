package net.serveros.modules.playergui.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.chat.ChatModule;
import net.serveros.modules.chat.gui.ChatSettingsGui;
import net.serveros.modules.playergui.model.DisabledFeatureBehavior;
import net.serveros.modules.playergui.model.PlayerHubConfig;
import net.serveros.modules.playergui.model.PlayerHubSection;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import net.serveros.modules.playergui.service.PlayerHubSectionRegistry;
import net.serveros.modules.spawn.SpawnModule;
import net.serveros.modules.warps.WarpsModule;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Main 45-slot ServerOS Player Hub GUI.
 * <p>
 * Centralized, GUI-first hub providing intuitive navigation for ordinary players across ServerOS features.
 * <p>
 * CRITICAL ARCHITECTURAL BOUNDARY:
 * This GUI strictly exposes player-authorized actions. Administrative Player Management,
 * Inventory moderation, and Staff Mode tools are NEVER exposed in this GUI under any circumstances.
 */
public class PlayerHubGui {

    private final ServerOSPlugin plugin;
    private final PlayerHubIntegrationService integrationService;
    private final PlayerHubSectionRegistry sectionRegistry;
    private final PlayerInfoGui playerInfoGui;
    private final PlayerRankInfoGui rankInfoGui;
    private final PlayerPreferencesGui preferencesGui;
    private final ServerInfoGui serverInfoGui;
    private final TpaHubGui tpaHubGui;

    public PlayerHubGui(
            ServerOSPlugin plugin,
            PlayerHubIntegrationService integrationService,
            PlayerHubSectionRegistry sectionRegistry,
            PlayerInfoGui playerInfoGui,
            PlayerRankInfoGui rankInfoGui,
            PlayerPreferencesGui preferencesGui,
            ServerInfoGui serverInfoGui,
            TpaHubGui tpaHubGui
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.integrationService = Objects.requireNonNull(integrationService, "integrationService cannot be null");
        this.sectionRegistry = Objects.requireNonNull(sectionRegistry, "sectionRegistry cannot be null");
        this.playerInfoGui = Objects.requireNonNull(playerInfoGui, "playerInfoGui cannot be null");
        this.rankInfoGui = Objects.requireNonNull(rankInfoGui, "rankInfoGui cannot be null");
        this.preferencesGui = Objects.requireNonNull(preferencesGui, "preferencesGui cannot be null");
        this.serverInfoGui = Objects.requireNonNull(serverInfoGui, "serverInfoGui cannot be null");
        this.tpaHubGui = Objects.requireNonNull(tpaHubGui, "tpaHubGui cannot be null");

        // Wire return-to-hub handlers on all sub-GUIs
        this.playerInfoGui.init(this::open);
        this.rankInfoGui.init(this::open);
        this.preferencesGui.init(this::open);
        this.serverInfoGui.init(this::open);
        this.tpaHubGui.init(this::open);
    }

    public void open(Player player) {
        if (player == null || !player.isOnline()) return;

        PlayerHubConfig config = PlayerHubConfig.loadFrom(plugin.getConfigurationService().getModuleConfig("player-gui"));
        Component title = plugin.getMessageService().parse(config.hubTitle());

        int rows = Math.clamp(config.hubRows(), 3, 6);
        Gui gui = new Gui(title, rows);
        fillBackground(gui);

        // Slot 4: Player Profile Card Header
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta skullMeta = skull.getItemMeta();
        if (skullMeta instanceof SkullMeta sm) {
            sm.setOwningPlayer(player);
        }
        skullMeta.displayName(plugin.getMessageService().parse("<gradient:#00c6ff:#0072ff><bold>" + player.getName() + "</bold></gradient>"));
        List<Component> skullLore = new ArrayList<>();
        skullLore.add(Component.empty());
        integrationService.getEffectiveRank(player).thenAccept(rank -> {
            skullLore.add(Component.text("Rank: ", NamedTextColor.GRAY).append(Component.text(rank.displayName(), NamedTextColor.WHITE)));
            skullLore.add(Component.text("Ping: ", NamedTextColor.GRAY)
                    .append(Component.text(player.getPing() + "ms", NamedTextColor.GREEN)));
            if (player.getWorld() != null) {
                skullLore.add(Component.text("World: ", NamedTextColor.GRAY)
                        .append(Component.text(player.getWorld().getName(), NamedTextColor.WHITE)));
            }
            integrationService.getVaultBalance(player).ifPresent(balance ->
                    skullLore.add(Component.text("Balance: ", NamedTextColor.GRAY)
                            .append(Component.text("$" + String.format("%.2f", balance), NamedTextColor.GOLD))));
            skullLore.add(Component.text("Playtime: ", NamedTextColor.GRAY)
                    .append(Component.text(integrationService.getFormattedPlaytime(player), NamedTextColor.YELLOW)));
            skullMeta.lore(skullLore);
            skull.setItemMeta(skullMeta);
            gui.setButton(4, GuiButton.of(skull, ctx -> {
                playSound(player, config.soundClick());
                playerInfoGui.open(player);
            }));
        });

        // Slot 10: Homes
        renderHomesButton(gui, player, config);

        // Slot 12: Warps
        renderWarpsButton(gui, player, config);

        // Slot 14: Spawn
        renderSpawnButton(gui, player, config);

        // Slot 16: TPA
        renderTpaButton(gui, player, config);

        // Slot 20: Player Profile
        ItemStack profileItem = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta profileMeta = profileItem.getItemMeta();
        profileMeta.displayName(Component.text("My Profile", NamedTextColor.GOLD, TextDecoration.BOLD));
        profileMeta.lore(List.of(
                Component.empty(),
                Component.text("View your detailed stats, vitals,", NamedTextColor.GRAY),
                Component.text("playtime, and session history.", NamedTextColor.GRAY),
                Component.empty(),
                Component.text("Click to view profile.", NamedTextColor.YELLOW)
        ));
        profileItem.setItemMeta(profileMeta);
        gui.setButton(20, GuiButton.of(profileItem, ctx -> {
            playSound(player, config.soundClick());
            playerInfoGui.open(player);
        }));

        // Slot 22: Rank Information
        ItemStack rankItem = new ItemStack(Material.EXPERIENCE_BOTTLE);
        ItemMeta rankMeta = rankItem.getItemMeta();
        rankMeta.displayName(Component.text("Rank & Permissions", NamedTextColor.AQUA, TextDecoration.BOLD));
        rankMeta.lore(List.of(
                Component.empty(),
                Component.text("Inspect your current rank prefix,", NamedTextColor.GRAY),
                Component.text("suffix, weight, and temporary expiry.", NamedTextColor.GRAY),
                Component.empty(),
                Component.text("Click to view rank details.", NamedTextColor.YELLOW)
        ));
        rankItem.setItemMeta(rankMeta);
        gui.setButton(22, GuiButton.of(rankItem, ctx -> {
            playSound(player, config.soundClick());
            rankInfoGui.open(player);
        }));

        // Slot 24: Chat Settings
        renderChatButton(gui, player, config);

        // Slot 29: Preferences
        ItemStack prefsItem = new ItemStack(Material.COMPARATOR);
        ItemMeta prefsMeta = prefsItem.getItemMeta();
        prefsMeta.displayName(Component.text("Player Preferences", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
        prefsMeta.lore(List.of(
                Component.empty(),
                Component.text("Toggle sidebar scoreboard, TPA requests,", NamedTextColor.GRAY),
                Component.text("mention chimes, and chat channels.", NamedTextColor.GRAY),
                Component.empty(),
                Component.text("Click to configure preferences.", NamedTextColor.YELLOW)
        ));
        prefsItem.setItemMeta(prefsMeta);
        gui.setButton(29, GuiButton.of(prefsItem, ctx -> {
            playSound(player, config.soundClick());
            preferencesGui.open(player);
        }));

        // Slot 33: Server Information
        ItemStack serverItem = new ItemStack(Material.CLOCK);
        ItemMeta serverMeta = serverItem.getItemMeta();
        serverMeta.displayName(Component.text("Server Information", NamedTextColor.GREEN, TextDecoration.BOLD));
        serverMeta.lore(List.of(
                Component.empty(),
                Component.text("View server software, TPS, MSPT,", NamedTextColor.GRAY),
                Component.text("memory usage, and active modules.", NamedTextColor.GRAY),
                Component.empty(),
                Component.text("Click to view server info.", NamedTextColor.YELLOW)
        ));
        serverItem.setItemMeta(serverMeta);
        gui.setButton(33, GuiButton.of(serverItem, ctx -> {
            playSound(player, config.soundClick());
            serverInfoGui.open(player);
        }));

        // Render any dynamic registered sections
        for (PlayerHubSection section : sectionRegistry.getAllSections()) {
            if (section.slot() >= 0 && section.slot() < gui.getSize() && gui.getButton(section.slot()) == null) {
                boolean moduleOk = section.requiredModuleId() == null || integrationService.isModuleEnabled(section.requiredModuleId());
                boolean permOk = section.requiredPermission() == null || player.hasPermission(section.requiredPermission());

                if (moduleOk && permOk) {
                    ItemStack customItem = new ItemStack(section.defaultMaterial());
                    ItemMeta meta = customItem.getItemMeta();
                    meta.displayName(plugin.getMessageService().parse(section.titleKey()));
                    List<Component> lore = new ArrayList<>();
                    lore.add(Component.empty());
                    for (String line : section.descriptionLines()) {
                        lore.add(plugin.getMessageService().parse(line));
                    }
                    meta.lore(lore);
                    customItem.setItemMeta(meta);
                    gui.setButton(section.slot(), GuiButton.of(customItem, ctx -> {
                        playSound(player, config.soundClick());
                        if (section.onClick() != null) {
                            section.onClick().accept(ctx);
                        }
                    }));
                }
            }
        }

        // Slot 40: Close Button (Centered on Row 4 of 5-row layout)
        int closeSlot = (rows >= 5) ? 40 : (rows * 9 - 5);
        ItemStack closeItem = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = closeItem.getItemMeta();
        closeMeta.displayName(Component.text("Close Menu", NamedTextColor.RED, TextDecoration.BOLD));
        closeMeta.lore(List.of(Component.text("Click to exit.", NamedTextColor.GRAY)));
        closeItem.setItemMeta(closeMeta);
        gui.setButton(closeSlot, GuiButton.of(closeItem, ctx -> player.closeInventory()));

        playSound(player, config.soundOpen());
        gui.open(player);
    }

    private void renderHomesButton(Gui gui, Player player, PlayerHubConfig config) {
        boolean enabled = integrationService.isModuleEnabled("homes");
        boolean perm = player.hasPermission("serveros.homes.use");

        if (!enabled || !perm) {
            handleDisabledFeature(gui, 10, "Homes", config, enabled);
            return;
        }

        int count = integrationService.getHomesCount(player);
        int limit = integrationService.getHomesLimit(player);
        ItemStack item = new ItemStack(Material.OAK_DOOR);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("My Homes", NamedTextColor.GOLD, TextDecoration.BOLD));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Saved Homes: ", NamedTextColor.GRAY)
                .append(Component.text(count + " / " + (limit == Integer.MAX_VALUE ? "∞" : limit), NamedTextColor.YELLOW)));
        lore.add(Component.empty());
        lore.add(Component.text("Click to open Homes Manager.", NamedTextColor.YELLOW));
        meta.lore(lore);
        item.setItemMeta(meta);

        gui.setButton(10, GuiButton.of(item, ctx -> {
            playSound(player, config.soundClick());
            integrationService.openHomesGui(player);
        }));
    }

    private void renderWarpsButton(Gui gui, Player player, PlayerHubConfig config) {
        boolean enabled = integrationService.isModuleEnabled("warps");
        boolean perm = player.hasPermission("serveros.warps.use");

        if (!enabled || !perm) {
            handleDisabledFeature(gui, 12, "Warps", config, enabled);
            return;
        }

        int count = integrationService.getAccessibleWarpsCount(player);
        ItemStack item = new ItemStack(Material.ENDER_EYE);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Server Warps", NamedTextColor.DARK_AQUA, TextDecoration.BOLD));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Available Warps: ", NamedTextColor.GRAY)
                .append(Component.text(count, NamedTextColor.AQUA)));
        lore.add(Component.empty());
        lore.add(Component.text("Click to browse warps.", NamedTextColor.YELLOW));
        meta.lore(lore);
        item.setItemMeta(meta);

        gui.setButton(12, GuiButton.of(item, ctx -> {
            playSound(player, config.soundClick());
            var optWarpsMod = plugin.getModuleManager().getModule("warps");
            if (optWarpsMod.isPresent() && optWarpsMod.get() instanceof WarpsModule warpsMod) {
                player.closeInventory();
                player.performCommand("warps");
            }
        }));
    }

    private void renderSpawnButton(Gui gui, Player player, PlayerHubConfig config) {
        boolean enabled = integrationService.isModuleEnabled("spawn");
        boolean perm = player.hasPermission("serveros.spawn.use");

        if (!enabled || !perm) {
            handleDisabledFeature(gui, 14, "Server Spawn", config, enabled);
            return;
        }

        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Server Spawn", NamedTextColor.YELLOW, TextDecoration.BOLD));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Teleport to the server spawn point.", NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("Left-Click: Teleport to spawn", NamedTextColor.GREEN));
        lore.add(Component.text("Right-Click: View spawn details", NamedTextColor.AQUA));
        meta.lore(lore);
        item.setItemMeta(meta);

        gui.setButton(14, GuiButton.of(item, ctx -> {
            if (ctx.clickType().isRightClick() || ctx.clickType().isShiftClick()) {
                var optSpawnMod = plugin.getModuleManager().getModule("spawn");
                if (optSpawnMod.isPresent() && optSpawnMod.get() instanceof SpawnModule spawnMod) {
                    playSound(player, config.soundClick());
                    spawnMod.getInfoGui().open(player);
                }
            } else {
                player.closeInventory();
                integrationService.teleportToSpawn(player);
            }
        }));
    }

    private void renderTpaButton(Gui gui, Player player, PlayerHubConfig config) {
        boolean enabled = integrationService.isModuleEnabled("tpa");
        boolean perm = player.hasPermission("serveros.tpa.use");

        if (!enabled || !perm) {
            handleDisabledFeature(gui, 16, "Teleport Requests", config, enabled);
            return;
        }

        int incoming = integrationService.getPendingIncomingTpaCount(player);
        int outgoing = integrationService.getPendingOutgoingTpaCount(player);

        ItemStack item = new ItemStack(Material.ENDER_PEARL);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Teleport Requests (TPA)", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Incoming: ", NamedTextColor.GRAY)
                .append(Component.text(incoming, incoming > 0 ? NamedTextColor.GREEN : NamedTextColor.WHITE)));
        lore.add(Component.text("Outgoing: ", NamedTextColor.GRAY)
                .append(Component.text(outgoing, outgoing > 0 ? NamedTextColor.YELLOW : NamedTextColor.WHITE)));
        lore.add(Component.empty());
        lore.add(Component.text("Click to manage requests.", NamedTextColor.YELLOW));
        meta.lore(lore);
        item.setItemMeta(meta);

        gui.setButton(16, GuiButton.of(item, ctx -> {
            playSound(player, config.soundClick());
            tpaHubGui.open(player);
        }));
    }

    private void renderChatButton(Gui gui, Player player, PlayerHubConfig config) {
        boolean enabled = integrationService.isModuleEnabled("chat");
        boolean perm = player.hasPermission("serveros.chat.use");

        if (!enabled || !perm) {
            handleDisabledFeature(gui, 24, "Chat Settings", config, enabled);
            return;
        }

        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Chat Settings", NamedTextColor.AQUA, TextDecoration.BOLD));
        meta.lore(List.of(
                Component.empty(),
                Component.text("Configure chat channels, mentions,", NamedTextColor.GRAY),
                Component.text("and manage your ignored players.", NamedTextColor.GRAY),
                Component.empty(),
                Component.text("Click to open chat settings.", NamedTextColor.YELLOW)
        ));
        item.setItemMeta(meta);

        gui.setButton(24, GuiButton.of(item, ctx -> {
            playSound(player, config.soundClick());
            var optChatMod = plugin.getModuleManager().getModule("chat");
            if (optChatMod.isPresent() && optChatMod.get() instanceof ChatModule chatMod) {
                new ChatSettingsGui(plugin, chatMod.getChatService(), player).open(player);
            }
        }));
    }

    private void handleDisabledFeature(Gui gui, int slot, String name, PlayerHubConfig config, boolean moduleEnabled) {
        if (config.disabledFeatureBehavior() == DisabledFeatureBehavior.GRAY_OUT) {
            ItemStack disabled = new ItemStack(Material.STRUCTURE_VOID);
            ItemMeta meta = disabled.getItemMeta();
            meta.displayName(Component.text(name, NamedTextColor.DARK_GRAY, TextDecoration.STRIKETHROUGH));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            lore.add(Component.text(moduleEnabled ? "No permission to access." : "Feature module disabled.", NamedTextColor.RED));
            meta.lore(lore);
            disabled.setItemMeta(meta);

            gui.setButton(slot, GuiButton.of(disabled, ctx -> playSound(ctx.player(), config.soundDisabled())));
        }
    }

    private void fillBackground(Gui gui) {
        ItemStack pane = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        meta.displayName(Component.empty());
        pane.setItemMeta(meta);

        ItemStack borderPane = new ItemStack(Material.CYAN_STAINED_GLASS_PANE);
        ItemMeta borderMeta = borderPane.getItemMeta();
        borderMeta.displayName(Component.empty());
        borderPane.setItemMeta(borderMeta);

        gui.fill(GuiButton.of(pane));
        gui.fillBorder(GuiButton.of(borderPane));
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

    public PlayerInfoGui getPlayerInfoGui() {
        return playerInfoGui;
    }

    public PlayerRankInfoGui getRankInfoGui() {
        return rankInfoGui;
    }

    public PlayerPreferencesGui getPreferencesGui() {
        return preferencesGui;
    }

    public ServerInfoGui getServerInfoGui() {
        return serverInfoGui;
    }

    public TpaHubGui getTpaHubGui() {
        return tpaHubGui;
    }
}
