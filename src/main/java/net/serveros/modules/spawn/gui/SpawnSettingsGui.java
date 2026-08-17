package net.serveros.modules.spawn.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.spawn.model.SpawnPoint;
import net.serveros.modules.spawn.model.SpawnResult;
import net.serveros.modules.spawn.model.SpawnRoutingMode;
import net.serveros.modules.spawn.model.SpawnType;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnProtectionService;
import net.serveros.modules.spawn.service.SpawnService;
import net.serveros.modules.spawn.service.SpawnTeleportService;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 36-slot administrative management GUI for ServerOS spawn points, routing modes, and protection policies.
 */
public class SpawnSettingsGui {

    private final ServerOSPlugin plugin;
    private final SpawnService spawnService;
    private final SpawnTeleportService teleportService;
    private final SpawnProtectionService protectionService;
    private final SpawnAuthorizationService authorizationService;
    private SpawnConfirmResetGui confirmResetGui;

    public SpawnSettingsGui(
            ServerOSPlugin plugin,
            SpawnService spawnService,
            SpawnTeleportService teleportService,
            SpawnProtectionService protectionService,
            SpawnAuthorizationService authorizationService
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.spawnService = Objects.requireNonNull(spawnService, "spawnService cannot be null");
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
        this.protectionService = Objects.requireNonNull(protectionService, "protectionService cannot be null");
        this.authorizationService = Objects.requireNonNull(authorizationService, "authorizationService cannot be null");
    }

    public void init(SpawnConfirmResetGui confirmResetGui) {
        this.confirmResetGui = confirmResetGui;
    }

    public void open(Player player) {
        if (player == null || !player.isOnline()) return;

        if (!authorizationService.canAdmin(player)) {
            plugin.getMessageService().send(player, "general.no-permission");
            return;
        }

        Gui gui = new Gui(Component.text("ServerOS Spawn Administration", NamedTextColor.DARK_AQUA, TextDecoration.BOLD), 4);
        fillBorder(gui);

        // Slot 10: Global Server Spawn
        gui.setButton(10, buildGlobalSpawnButton(player));

        // Slot 12: First-Join Spawn
        gui.setButton(12, buildFirstJoinButton(player));

        // Slot 14: World Spawns Overview
        gui.setButton(14, buildWorldSpawnsButton(player));

        // Slot 16: Group Spawns Overview
        gui.setButton(16, buildGroupSpawnsButton(player));

        // Slot 20: Routing Mode Selector
        gui.setButton(20, buildRoutingModeButton(player));

        // Slot 22: Respawn Policies
        gui.setButton(22, buildRespawnPoliciesButton(player));

        // Slot 24: Void-Fall Protection
        gui.setButton(24, buildVoidProtectionButton(player));

        // Slot 31: Close Button
        gui.setButton(31, buildCloseButton(player));

        gui.open(player);
    }

    private GuiButton buildGlobalSpawnButton(Player player) {
        Optional<SpawnPoint> opt = spawnService.getGlobalSpawn();
        ItemStack item = new ItemStack(Material.BEACON);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Global Server Spawn", NamedTextColor.GOLD, TextDecoration.BOLD));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        if (opt.isPresent()) {
            SpawnPoint p = opt.get();
            lore.add(Component.text("Status: ", NamedTextColor.GRAY).append(Component.text("Configured", NamedTextColor.GREEN)));
            lore.add(Component.text("World: ", NamedTextColor.GRAY).append(Component.text(p.worldName(), NamedTextColor.WHITE)));
            lore.add(Component.text(String.format("Coords: %.1f / %.1f / %.1f", p.x(), p.y(), p.z()), NamedTextColor.WHITE));
            lore.add(Component.text(String.format("Yaw/Pitch: %.1f / %.1f", p.yaw(), p.pitch()), NamedTextColor.DARK_GRAY));
            lore.add(Component.empty());
            lore.add(Component.text("Left-Click: Teleport to Global Spawn", NamedTextColor.YELLOW));
            lore.add(Component.text("Shift-Right-Click: Set to Current Location", NamedTextColor.AQUA));
            lore.add(Component.text("Middle-Click: Reset / Delete Spawn", NamedTextColor.RED));
        } else {
            lore.add(Component.text("Status: ", NamedTextColor.GRAY).append(Component.text("Not Configured", NamedTextColor.RED)));
            lore.add(Component.empty());
            lore.add(Component.text("Shift-Right-Click: Set to Current Location", NamedTextColor.AQUA));
        }
        meta.lore(lore);
        item.setItemMeta(meta);

        return new GuiButton(item, ctx -> {
            if (ctx.clickType().isLeftClick()) {
                if (opt.isPresent()) {
                    Location loc = opt.get().toLocation(plugin.getServer());
                    if (loc != null) {
                        player.closeInventory();
                        teleportService.startTeleport(player, loc, SpawnType.GLOBAL, "Global Spawn");
                    }
                }
            } else if (ctx.clickType().isRightClick() && ctx.clickType().isShiftClick()) {
                spawnService.setGlobalSpawn(player, player.getLocation()).thenAccept(res -> {
                    plugin.getServer().getScheduler().runTask(plugin, () -> {
                        if (res == SpawnResult.SUCCESS) {
                            plugin.getMessageService().send(player, "spawn.set.global-success");
                            open(player);
                        }
                    });
                });
            } else if (ctx.clickType() == org.bukkit.event.inventory.ClickType.MIDDLE && opt.isPresent()) {
                if (confirmResetGui != null) {
                    confirmResetGui.open(player, SpawnService.KEY_GLOBAL, "Global Spawn", () -> open(player));
                }
            }
        });
    }

    private GuiButton buildFirstJoinButton(Player player) {
        Optional<SpawnPoint> opt = spawnService.getFirstJoinSpawn();
        boolean enabled = spawnService.isFirstJoinEnabled();
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("First-Join Spawn", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Enabled in Config: ", NamedTextColor.GRAY)
                .append(Component.text(enabled ? "TRUE" : "FALSE", enabled ? NamedTextColor.GREEN : NamedTextColor.RED)));
        if (opt.isPresent()) {
            SpawnPoint p = opt.get();
            lore.add(Component.text("World: ", NamedTextColor.GRAY).append(Component.text(p.worldName(), NamedTextColor.WHITE)));
            lore.add(Component.text(String.format("Coords: %.1f / %.1f / %.1f", p.x(), p.y(), p.z()), NamedTextColor.WHITE));
            lore.add(Component.empty());
            lore.add(Component.text("Left-Click: Teleport to First-Join Spawn", NamedTextColor.YELLOW));
            lore.add(Component.text("Shift-Right-Click: Set to Current Location", NamedTextColor.AQUA));
            lore.add(Component.text("Middle-Click: Reset / Delete Spawn", NamedTextColor.RED));
        } else {
            lore.add(Component.text("Spawn Point: ", NamedTextColor.GRAY).append(Component.text("Not Configured (Falls back to Global)", NamedTextColor.GRAY)));
            lore.add(Component.empty());
            lore.add(Component.text("Shift-Right-Click: Set to Current Location", NamedTextColor.AQUA));
        }
        meta.lore(lore);
        item.setItemMeta(meta);

        return new GuiButton(item, ctx -> {
            if (ctx.clickType().isLeftClick() && opt.isPresent()) {
                Location loc = opt.get().toLocation(plugin.getServer());
                if (loc != null) {
                    player.closeInventory();
                    teleportService.startTeleport(player, loc, SpawnType.FIRST_JOIN, "First-Join Spawn");
                }
            } else if (ctx.clickType().isRightClick() && ctx.clickType().isShiftClick()) {
                spawnService.setFirstJoinSpawn(player, player.getLocation()).thenAccept(res -> {
                    plugin.getServer().getScheduler().runTask(plugin, () -> {
                        if (res == SpawnResult.SUCCESS) {
                            plugin.getMessageService().send(player, "spawn.set.first-join-success");
                            open(player);
                        }
                    });
                });
            } else if (ctx.clickType() == org.bukkit.event.inventory.ClickType.MIDDLE && opt.isPresent()) {
                if (confirmResetGui != null) {
                    confirmResetGui.open(player, SpawnService.KEY_FIRST_JOIN, "First-Join Spawn", () -> open(player));
                }
            }
        });
    }

    private GuiButton buildWorldSpawnsButton(Player player) {
        List<SpawnPoint> worlds = spawnService.getAllWorldSpawns();
        World curWorld = player.getWorld();
        Optional<SpawnPoint> curWorldSpawn = spawnService.getWorldSpawn(curWorld.getUID());

        ItemStack item = new ItemStack(Material.GRASS_BLOCK);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("World Spawns", NamedTextColor.GREEN, TextDecoration.BOLD));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Total Configured World Spawns: ", NamedTextColor.GRAY)
                .append(Component.text(worlds.size(), NamedTextColor.WHITE)));
        lore.add(Component.text("Current World (" + curWorld.getName() + "): ", NamedTextColor.GRAY)
                .append(Component.text(curWorldSpawn.isPresent() ? "Configured" : "Default / Vanilla", curWorldSpawn.isPresent() ? NamedTextColor.GREEN : NamedTextColor.YELLOW)));
        lore.add(Component.empty());
        lore.add(Component.text("Shift-Right-Click: Set Spawn for Current World (" + curWorld.getName() + ")", NamedTextColor.AQUA));
        if (curWorldSpawn.isPresent()) {
            lore.add(Component.text("Middle-Click: Reset Current World Spawn", NamedTextColor.RED));
        }
        meta.lore(lore);
        item.setItemMeta(meta);

        return new GuiButton(item, ctx -> {
            if (ctx.clickType().isRightClick() && ctx.clickType().isShiftClick()) {
                spawnService.setWorldSpawn(player, curWorld, player.getLocation()).thenAccept(res -> {
                    plugin.getServer().getScheduler().runTask(plugin, () -> {
                        if (res == SpawnResult.SUCCESS) {
                            plugin.getMessageService().send(player, "spawn.set.world-success");
                            open(player);
                        }
                    });
                });
            } else if (ctx.clickType() == org.bukkit.event.inventory.ClickType.MIDDLE && curWorldSpawn.isPresent()) {
                if (confirmResetGui != null) {
                    confirmResetGui.open(player, SpawnService.PREFIX_WORLD + curWorld.getUID(), curWorld.getName() + " Spawn", () -> open(player));
                }
            }
        });
    }

    private GuiButton buildGroupSpawnsButton(Player player) {
        List<SpawnPoint> groups = spawnService.getAllGroupSpawns();
        ItemStack item = new ItemStack(Material.GOLD_INGOT);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Group & Rank Spawns", NamedTextColor.GOLD, TextDecoration.BOLD));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Configured Group Spawns: ", NamedTextColor.GRAY)
                .append(Component.text(groups.size(), NamedTextColor.WHITE)));
        if (groups.isEmpty()) {
            lore.add(Component.text("No rank spawns configured.", NamedTextColor.DARK_GRAY));
        } else {
            for (SpawnPoint p : groups) {
                lore.add(Component.text("• " + p.groupRankId() + " (Priority: " + p.priority() + ")", NamedTextColor.YELLOW));
            }
        }
        lore.add(Component.empty());
        lore.add(Component.text("Use /spawn set group <rank> to configure", NamedTextColor.GRAY));
        meta.lore(lore);
        item.setItemMeta(meta);

        return new GuiButton(item, ctx -> {});
    }

    private GuiButton buildRoutingModeButton(Player player) {
        SpawnRoutingMode mode = spawnService.getRoutingMode();
        ItemStack item = new ItemStack(Material.REPEATER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Routing Mode", NamedTextColor.AQUA, TextDecoration.BOLD));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Active Mode: ", NamedTextColor.GRAY)
                .append(Component.text(mode.name(), NamedTextColor.YELLOW, TextDecoration.BOLD)));
        lore.add(Component.empty());
        if (mode == SpawnRoutingMode.GLOBAL_FIRST) {
            lore.add(Component.text("1. Group Spawn (if applicable)", NamedTextColor.WHITE));
            lore.add(Component.text("2. Global ServerOS Spawn", NamedTextColor.WHITE));
            lore.add(Component.text("3. World ServerOS Spawn", NamedTextColor.WHITE));
            lore.add(Component.text("4. Vanilla World Spawn", NamedTextColor.WHITE));
        } else {
            lore.add(Component.text("1. Group Spawn (if applicable)", NamedTextColor.WHITE));
            lore.add(Component.text("2. World ServerOS Spawn", NamedTextColor.WHITE));
            lore.add(Component.text("3. Global ServerOS Spawn", NamedTextColor.WHITE));
            lore.add(Component.text("4. Vanilla World Spawn", NamedTextColor.WHITE));
        }
        lore.add(Component.empty());
        lore.add(Component.text("Configured via modules/spawn.yml", NamedTextColor.DARK_GRAY));
        meta.lore(lore);
        item.setItemMeta(meta);

        return new GuiButton(item, ctx -> {});
    }

    private GuiButton buildRespawnPoliciesButton(Player player) {
        ItemStack item = new ItemStack(Material.RED_BED);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Respawn Routing Policies", NamedTextColor.RED, TextDecoration.BOLD));

        boolean forceServer = spawnService.isForceServerSpawnOnRespawn();
        boolean bedOverride = spawnService.isOverrideBedSpawn();
        boolean anchorOverride = spawnService.isOverrideAnchorSpawn();

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Force Server Spawn: ", NamedTextColor.GRAY)
                .append(Component.text(forceServer ? "ENABLED" : "DISABLED", forceServer ? NamedTextColor.GREEN : NamedTextColor.RED)));
        lore.add(Component.text("Override Bed Spawn: ", NamedTextColor.GRAY)
                .append(Component.text(bedOverride ? "ENABLED" : "DISABLED", bedOverride ? NamedTextColor.GREEN : NamedTextColor.RED)));
        lore.add(Component.text("Override Respawn Anchor: ", NamedTextColor.GRAY)
                .append(Component.text(anchorOverride ? "ENABLED" : "DISABLED", anchorOverride ? NamedTextColor.GREEN : NamedTextColor.RED)));
        lore.add(Component.empty());
        lore.add(Component.text("Configured via modules/spawn.yml", NamedTextColor.DARK_GRAY));
        meta.lore(lore);
        item.setItemMeta(meta);

        return new GuiButton(item, ctx -> {});
    }

    private GuiButton buildVoidProtectionButton(Player player) {
        boolean enabled = protectionService.isVoidProtectionEnabled();
        double threshold = protectionService.getVoidThreshold();

        ItemStack item = new ItemStack(Material.ENDER_PEARL);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Void-Fall Rescue", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Status: ", NamedTextColor.GRAY)
                .append(Component.text(enabled ? "ENABLED" : "DISABLED", enabled ? NamedTextColor.GREEN : NamedTextColor.RED)));
        lore.add(Component.text("Y-Threshold: ", NamedTextColor.GRAY)
                .append(Component.text(String.format("%.1f", threshold), NamedTextColor.WHITE)));
        lore.add(Component.empty());
        lore.add(Component.text("Rescues falling players safely to spawn.", NamedTextColor.GRAY));
        meta.lore(lore);
        item.setItemMeta(meta);

        return new GuiButton(item, ctx -> {});
    }

    private GuiButton buildCloseButton(Player player) {
        ItemStack item = new ItemStack(Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Close Menu", NamedTextColor.RED, TextDecoration.BOLD));
        item.setItemMeta(meta);

        return new GuiButton(item, ctx -> player.closeInventory());
    }

    private void fillBorder(Gui gui) {
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        meta.displayName(Component.empty());
        pane.setItemMeta(meta);
        GuiButton border = new GuiButton(pane, ctx -> {});
        gui.fillBorder(border);
    }
}
