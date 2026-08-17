package net.serveros.modules.players.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.core.util.TextUtils;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import net.serveros.modules.players.profile.model.PlayerProfile;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.players.punishment.model.ModerationResult;
import net.serveros.modules.players.punishment.service.PunishmentService;
import net.serveros.modules.players.utility.service.PlayerUtilityService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Administrative profile and moderation management hub for an individual player.
 */
public class PlayerProfileGui {

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private final ServerOSPlugin plugin;
    private final PlayerProfileService profileService;
    private final PunishmentService punishmentService;
    private final PlayerFreezeService freezeService;
    private final PlayerUtilityService utilityService;
    private final StaffAuthorityService authorityService;
    private final PunishModalGui punishModalGui;
    private final PunishmentHistoryGui historyGui;
    private PlayerListGui playerListGui;

    public PlayerProfileGui(
            ServerOSPlugin plugin,
            PlayerProfileService profileService,
            PunishmentService punishmentService,
            PlayerFreezeService freezeService,
            PlayerUtilityService utilityService,
            StaffAuthorityService authorityService,
            PunishModalGui punishModalGui,
            PunishmentHistoryGui historyGui
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.profileService = Objects.requireNonNull(profileService, "profileService cannot be null");
        this.punishmentService = Objects.requireNonNull(punishmentService, "punishmentService cannot be null");
        this.freezeService = Objects.requireNonNull(freezeService, "freezeService cannot be null");
        this.utilityService = Objects.requireNonNull(utilityService, "utilityService cannot be null");
        this.authorityService = Objects.requireNonNull(authorityService, "authorityService cannot be null");
        this.punishModalGui = Objects.requireNonNull(punishModalGui, "punishModalGui cannot be null");
        this.historyGui = Objects.requireNonNull(historyGui, "historyGui cannot be null");
    }

    public void init(PlayerListGui playerListGui) {
        this.playerListGui = Objects.requireNonNull(playerListGui, "playerListGui cannot be null");
    }

    public void open(Player viewer, PlayerProfile profile) {
        Player target = plugin.getServer().getPlayer(profile.uuid());
        boolean isOnline = target != null && target.isOnline();

        Component title = Component.text("Profile: " + profile.username(), NamedTextColor.GOLD);
        Gui gui = new Gui(title, 4);

        // Slot 4: Player Head Overview
        ItemStack head = createOverviewHead(viewer, profile, target, isOnline);
        gui.setButton(4, GuiButton.of(head));

        boolean canModerate = authorityService.canPunish(viewer, profile.uuid());

        // Slot 18: Inspect Inventory (Optional Integration)
        var optInv = plugin.getModuleManager().getModule("inventory");
        if (optInv.isPresent() && optInv.get() instanceof net.serveros.modules.inventory.InventoryModule invMod) {
            boolean canViewInv = plugin.getPermissionService().hasPermission(viewer, "serveros.inventory.view") || viewer.isOp();
            gui.setButton(18, createButton(Material.CHEST, "<yellow><bold>Inspect Inventory</bold></yellow>", canViewInv, "View & manage player inventory", ctx -> {
                new net.serveros.modules.inventory.gui.InventoryViewerGui(
                        plugin,
                        invMod.getInventoryService(),
                        invMod.getSyncService(),
                        profileService,
                        profile.uuid(),
                        profile.username()
                ).open(viewer);
            }));
        }

        // Slot 19: Heal & Feed
        boolean canHeal = isOnline && (plugin.getPermissionService().hasPermission(viewer, "serveros.players.heal") || viewer.isOp());
        gui.setButton(19, createButton(Material.GLISTERING_MELON_SLICE, "<green><bold>Heal & Feed</bold></green>", canHeal, "Restore full health and food", ctx -> {
            utilityService.heal(target);
            utilityService.feed(target);
            plugin.getMessageService().send(viewer, "players.heal.success-other", PlaceholderRegistry.of("player", profile.username()));
            open(viewer, profile);
        }));

        // Slot 20: Flight Mode
        boolean canFly = isOnline && (plugin.getPermissionService().hasPermission(viewer, "serveros.players.fly") || viewer.isOp());
        gui.setButton(20, createButton(Material.FEATHER, "<aqua><bold>Toggle Flight</bold></aqua>", canFly, "Toggle flight capability", ctx -> {
            boolean flying = utilityService.toggleFly(target);
            plugin.getMessageService().send(viewer, flying ? "players.fly.enabled-other" : "players.fly.disabled-other", PlaceholderRegistry.of("player", profile.username()));
            open(viewer, profile);
        }));

        // Slot 21: Godmode
        boolean canGod = isOnline && (plugin.getPermissionService().hasPermission(viewer, "serveros.players.god") || viewer.isOp());
        gui.setButton(21, createButton(Material.GOLDEN_APPLE, "<gold><bold>Toggle Godmode</bold></gold>", canGod, "Toggle complete invulnerability", ctx -> {
            boolean god = utilityService.toggleGodMode(target);
            plugin.getMessageService().send(viewer, god ? "players.god.enabled-other" : "players.god.disabled-other", PlaceholderRegistry.of("player", profile.username()));
            open(viewer, profile);
        }));

        // Slot 22: Teleport to Player
        boolean canTp = isOnline && (plugin.getPermissionService().hasPermission(viewer, "serveros.players.admin") || viewer.isOp());
        gui.setButton(22, createButton(Material.ENDER_PEARL, "<light_purple><bold>Teleport to Player</bold></light_purple>", canTp, "Teleport directly to player location", ctx -> {
            viewer.closeInventory();
            viewer.teleportAsync(target.getLocation());
        }));

        // Slot 23: Freeze / Unfreeze
        boolean isFrozen = isOnline && freezeService.isFrozen(target);
        boolean canFreeze = isOnline && canModerate && (plugin.getPermissionService().hasPermission(viewer, "serveros.players.freeze") || viewer.isOp());
        Material freezeMat = isFrozen ? Material.BLUE_ICE : Material.PACKED_ICE;
        String freezeLabel = isFrozen ? "<aqua><bold>Unfreeze Player</bold></aqua>" : "<aqua><bold>Freeze Player</bold></aqua>";
        gui.setButton(23, createButton(freezeMat, freezeLabel, canFreeze, isFrozen ? "Remove freeze restriction" : "Lock player movement and interactions", ctx -> {
            if (isFrozen) {
                freezeService.unfreeze(viewer, target, "Unfrozen via Profile GUI").thenAccept(res -> open(viewer, profile));
            } else {
                freezeService.freeze(viewer, target, "Frozen via Profile GUI").thenAccept(res -> open(viewer, profile));
            }
        }));

        // Slot 24: Punish Player
        boolean canPunish = canModerate && (plugin.getPermissionService().hasPermission(viewer, "serveros.players.punish") || viewer.isOp());
        gui.setButton(24, createButton(Material.IRON_AXE, "<red><bold>Punish Player</bold></red>", canPunish, "Open visual punishment wizard", ctx -> {
            punishModalGui.open(viewer, profile.uuid(), profile.username());
        }));

        // Slot 25: Punishment History
        boolean canHistory = plugin.getPermissionService().hasPermission(viewer, "serveros.players.history") || viewer.isOp();
        gui.setButton(25, createButton(Material.WRITABLE_BOOK, "<gold><bold>Punishment History</bold></gold>", canHistory, "View past and active sanctions", ctx -> {
            historyGui.open(viewer, profile.uuid(), profile.username(), 0);
        }));

        // Slot 26: Manage Rank & Permissions (Optional Integration)
        var optRanks = plugin.getModuleManager().getModule("ranks");
        if (optRanks.isPresent() && optRanks.get() instanceof net.serveros.modules.ranks.RanksModule rankMod) {
            boolean canRank = plugin.getPermissionService().hasPermission(viewer, "serveros.ranks.assign") || viewer.isOp();
            gui.setButton(26, createButton(Material.NETHER_STAR, "<gold><bold>Rank & Permissions</bold></gold>", canRank, "Assign or inspect player rank and permissions", ctx -> {
                new net.serveros.modules.ranks.gui.PlayerRankGui(
                        plugin,
                        rankMod.getRankService(),
                        profile.uuid(),
                        profile.username()
                ).open(viewer);
            }));
        }

        // Slot 31: Back to Player List
        ItemStack back = createItem(Material.ARROW, "<aqua>« Back to Player List</aqua>");
        gui.setButton(31, GuiButton.of(back, ctx -> playerListGui.open(viewer, 0)));

        plugin.getGuiService().openGui(viewer, gui);
    }

    private ItemStack createOverviewHead(Player viewer, PlayerProfile profile, Player target, boolean isOnline) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        if (meta != null) {
            if (isOnline) {
                meta.setOwningPlayer(target);
            }
            meta.displayName(plugin.getMessageService().parseRaw("<gradient:#00c6ff:#0072ff><bold>" + profile.username() + "</bold></gradient>"));

            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            lore.add(plugin.getMessageService().parseRaw("<gray>Status: " + (isOnline ? "<green>ONLINE</green>" : "<red>OFFLINE</red>") + "</gray>"));
            if (isOnline) {
                String group = plugin.getPermissionService().getPrimaryGroup(target);
                int auth = authorityService.getAuthority(target);
                lore.add(plugin.getMessageService().parseRaw("<gray>Rank: <gold>" + group + "</gold> <dark_gray>(Authority: " + auth + ")</dark_gray></gray>"));
            }
            lore.add(plugin.getMessageService().parseRaw("<gray>UUID: <dark_gray>" + profile.uuid() + "</dark_gray></gray>"));

            boolean canSeeIp = plugin.getPermissionService().hasPermission(viewer, "serveros.players.info.ip") || viewer.isOp();
            lore.add(plugin.getMessageService().parseRaw("<gray>Last IP: <white>" + (canSeeIp ? profile.lastIp() : "***.***.***.***") + "</white></gray>"));

            lore.add(plugin.getMessageService().parseRaw("<gray>Playtime: <white>" + TextUtils.formatDuration(profile.playTimeMillis()) + "</white></gray>"));
            lore.add(plugin.getMessageService().parseRaw("<gray>First Joined: <white>" + DATE_FORMAT.format(new Date(profile.firstSeen())) + "</white></gray>"));
            lore.add(plugin.getMessageService().parseRaw("<gray>Last Seen: <white>" + DATE_FORMAT.format(new Date(profile.lastSeen())) + "</white></gray>"));

            if (isOnline) {
                lore.add(Component.empty());
                lore.add(plugin.getMessageService().parseRaw("<gray>World: <white>" + target.getWorld().getName() + "</white></gray>"));
                lore.add(plugin.getMessageService().parseRaw("<gray>Coordinates: <white>" + String.format("%.1f, %.1f, %.1f", target.getLocation().getX(), target.getLocation().getY(), target.getLocation().getZ()) + "</white></gray>"));
                lore.add(plugin.getMessageService().parseRaw("<gray>Health: <red>" + String.format("%.1f/%.1f", target.getHealth(), 20.0) + " ❤</red></gray>"));
                lore.add(plugin.getMessageService().parseRaw("<gray>Food: <gold>" + target.getFoodLevel() + "/20</gold></gray>"));
            }

            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private GuiButton createButton(Material material, String nameMiniMessage, boolean permitted, String description, java.util.function.Consumer<net.serveros.core.gui.GuiContext> action) {
        if (!permitted) {
            ItemStack locked = new ItemStack(Material.GRAY_DYE);
            ItemMeta meta = locked.getItemMeta();
            if (meta != null) {
                meta.displayName(plugin.getMessageService().parseRaw("<gray><strikethrough>" + nameMiniMessage + "</strikethrough></gray>"));
                List<Component> lore = new ArrayList<>();
                lore.add(Component.empty());
                lore.add(plugin.getMessageService().parseRaw("<red>🔒 Action locked (No permission or offline)</red>"));
                meta.lore(lore);
                locked.setItemMeta(meta);
            }
            return GuiButton.of(locked);
        }

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMessageService().parseRaw(nameMiniMessage));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            lore.add(plugin.getMessageService().parseRaw("<gray>" + description + "</gray>"));
            lore.add(Component.empty());
            lore.add(plugin.getMessageService().parseRaw("<yellow>▶ Click to execute</yellow>"));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return GuiButton.of(item, action);
    }

    private ItemStack createItem(Material material, String nameMiniMessage) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMessageService().parseRaw(nameMiniMessage));
            item.setItemMeta(meta);
        }
        return item;
    }
}
