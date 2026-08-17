package net.serveros.modules.staff.listener;

import net.serveros.ServerOSPlugin;
import net.serveros.core.location.LocationService;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.modules.inventory.gui.InventoryPlayerSelectionGui;
import net.serveros.modules.inventory.gui.InventoryViewerGui;
import net.serveros.modules.inventory.service.InventoryService;
import net.serveros.modules.inventory.service.InventorySyncService;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.staff.gui.StaffModeGui;
import net.serveros.modules.staff.gui.StaffTeleportGui;
import net.serveros.modules.staff.model.StaffSession;
import net.serveros.modules.staff.model.StaffToolType;
import net.serveros.modules.staff.service.SpectateService;
import net.serveros.modules.staff.service.StaffChatService;
import net.serveros.modules.staff.service.StaffInventoryService;
import net.serveros.modules.staff.service.StaffModeService;
import net.serveros.modules.staff.service.StaffNotificationService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Listener managing staff tool interactions, left/right clicks, and tool item drop/move protection.
 */
public class StaffInteractListener implements Listener {

    private final ServerOSPlugin plugin;
    private final StaffModeService staffModeService;
    private final StaffInventoryService inventoryService;
    private final VanishService vanishService;
    private final SpectateService spectateService;
    private final StaffChatService staffChatService;
    private final StaffNotificationService notificationService;
    private final PlayerFreezeService freezeService;
    private final InventoryService playerInventoryService;
    private final InventorySyncService inventorySyncService;
    private final PlayerProfileService profileService;

    public StaffInteractListener(
            ServerOSPlugin plugin,
            StaffModeService staffModeService,
            StaffInventoryService inventoryService,
            VanishService vanishService,
            SpectateService spectateService,
            StaffChatService staffChatService,
            StaffNotificationService notificationService,
            PlayerFreezeService freezeService,
            InventoryService playerInventoryService,
            InventorySyncService inventorySyncService,
            PlayerProfileService profileService
    ) {
        this.plugin = plugin;
        this.staffModeService = staffModeService;
        this.inventoryService = inventoryService;
        this.vanishService = vanishService;
        this.spectateService = spectateService;
        this.staffChatService = staffChatService;
        this.notificationService = notificationService;
        this.freezeService = freezeService;
        this.playerInventoryService = playerInventoryService;
        this.inventorySyncService = inventorySyncService;
        this.profileService = profileService;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (item == null || !inventoryService.isStaffTool(item)) return;

        event.setCancelled(true);
        UUID uuid = player.getUniqueId();

        if (!staffModeService.isInStaffMode(uuid)) {
            player.getInventory().remove(item);
            return;
        }

        Optional<StaffSession> optSession = staffModeService.getSession(uuid);
        if (optSession.isEmpty() || !inventoryService.isValidToolForSession(item, uuid, optSession.get().sessionUuid())) {
            player.getInventory().remove(item);
            return;
        }

        StaffToolType toolType = inventoryService.getToolType(item);
        if (toolType == null || !player.hasPermission(toolType.getPermission())) return;

        Action action = event.getAction();
        boolean isLeftClick = action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK;
        boolean isRightClick = action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK;

        switch (toolType) {
            case PLAYER_BROWSER -> {
                if (isRightClick || isLeftClick) {
                    new InventoryPlayerSelectionGui(plugin, playerInventoryService, inventorySyncService, profileService, false).open(player);
                }
            }
            case TELEPORT_TOOL -> {
                if (isLeftClick) {
                    performSafeForwardTeleport(player);
                } else if (isRightClick) {
                    new StaffTeleportGui(plugin, staffModeService, profileService).open(player);
                }
            }
            case INSPECT_INVENTORY -> {
                if (isRightClick) {
                    new InventoryPlayerSelectionGui(plugin, playerInventoryService, inventorySyncService, profileService, false).open(player);
                }
            }
            case RANDOM_TELEPORT -> {
                if (isRightClick || isLeftClick) {
                    performRandomTeleport(player);
                }
            }
            case SPECTATE_TOOL -> {
                if (isLeftClick && spectateService.isSpectating(uuid)) {
                    spectateService.stopSpectating(player);
                } else if (isRightClick) {
                    new StaffTeleportGui(plugin, staffModeService, profileService).open(player);
                }
            }
            case STAFF_CHAT_TOGGLE -> {
                if (isRightClick || isLeftClick) {
                    boolean toggled = staffChatService.toggle(uuid);
                    plugin.getMessageService().send(player, toggled ? "staff.chat.toggled-on" : "staff.chat.toggled-off");
                }
            }
            case MODERATION_MENU -> {
                if (isRightClick || isLeftClick) {
                    new StaffModeGui(plugin, staffModeService, vanishService, spectateService, staffChatService,
                            notificationService, null, playerInventoryService, inventorySyncService, profileService).open(player);
                }
            }
            case EXIT_STAFF_MODE -> {
                if (isRightClick || isLeftClick) {
                    staffModeService.exitStaffMode(player);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        Entity clicked = event.getRightClicked();
        if (!(clicked instanceof Player target)) return;

        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || !inventoryService.isStaffTool(item)) return;

        event.setCancelled(true);
        UUID uuid = player.getUniqueId();

        if (!staffModeService.isInStaffMode(uuid)) return;
        Optional<StaffSession> optSession = staffModeService.getSession(uuid);
        if (optSession.isEmpty() || !inventoryService.isValidToolForSession(item, uuid, optSession.get().sessionUuid())) return;

        StaffToolType toolType = inventoryService.getToolType(item);
        if (toolType == null || !player.hasPermission(toolType.getPermission())) return;

        switch (toolType) {
            case INSPECT_INVENTORY -> {
                if (playerInventoryService != null) {
                    new InventoryViewerGui(plugin, playerInventoryService, inventorySyncService, profileService, target.getUniqueId(), target.getName()).open(player);
                }
            }
            case FREEZE_TOOL -> {
                if (freezeService != null) {
                    boolean currentlyFrozen = freezeService.isFrozen(target);
                    if (currentlyFrozen) {
                        freezeService.unfreeze(player, target, "Staff Tool Unfreeze");
                    } else {
                        freezeService.freeze(player, target, "Staff Tool Investigation");
                    }
                }
            }
            case SPECTATE_TOOL -> {
                spectateService.startSpectating(player, target);
            }
            case PLAYER_BROWSER -> {
                new InventoryViewerGui(plugin, playerInventoryService, inventorySyncService, profileService, target.getUniqueId(), target.getName()).open(player);
            }
        }
    }

    private void performSafeForwardTeleport(Player player) {
        Location eye = player.getEyeLocation();
        Block targetBlock = player.getTargetBlockExact(10);
        Location dest;

        if (targetBlock != null) {
            dest = targetBlock.getLocation().add(0.5, 1.0, 0.5);
            dest.setYaw(player.getLocation().getYaw());
            dest.setPitch(player.getLocation().getPitch());
        } else {
            dest = eye.add(eye.getDirection().multiply(6.0));
        }

        if (plugin.getLocationService() != null) {
            TeleportSafetyStatus safety = plugin.getLocationService().checkSafety(dest);
            if (!safety.isSafe()) {
                plugin.getMessageService().send(player, "staff.teleport.unsafe-forward");
                return;
            }
        }

        player.teleport(dest);
        plugin.getMessageService().send(player, "staff.teleport.forward-success");
    }

    private void performRandomTeleport(Player staff) {
        List<Player> candidates = new ArrayList<>();
        if (plugin.getServer() != null) {
            for (Player p : plugin.getServer().getOnlinePlayers()) {
                if (!p.equals(staff) && !staffModeService.isInStaffMode(p.getUniqueId()) &&
                        !vanishService.isVanished(p.getUniqueId()) && p.getGameMode() != GameMode.SPECTATOR) {
                    candidates.add(p);
                }
            }
        }

        if (candidates.isEmpty()) {
            plugin.getMessageService().send(staff, "staff.teleport.no-eligible-players");
            return;
        }

        Player chosen = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        staff.teleport(chosen.getLocation());
        plugin.getMessageService().send(staff, "staff.teleport.random-success",
                net.serveros.core.message.PlaceholderRegistry.of("player", chosen.getName()));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (staffModeService.isInStaffMode(player.getUniqueId()) || inventoryService.isStaffTool(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (staffModeService.isInStaffMode(player.getUniqueId())) {
            ItemStack current = event.getCurrentItem();
            ItemStack cursor = event.getCursor();
            if (inventoryService.isStaffTool(current) || inventoryService.isStaffTool(cursor)) {
                event.setCancelled(true);
            }
        }
    }
}
