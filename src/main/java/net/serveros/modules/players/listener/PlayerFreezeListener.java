package net.serveros.modules.players.listener;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Event listener locking movement, block modifications, and interactions for frozen players.
 */
public class PlayerFreezeListener implements Listener {

    private final ServerOSPlugin plugin;
    private final PlayerFreezeService freezeService;

    public PlayerFreezeListener(ServerOSPlugin plugin, PlayerFreezeService freezeService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.freezeService = Objects.requireNonNull(freezeService, "freezeService cannot be null");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!freezeService.isFrozen(player)) return;

        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;

        // Allow rotation, cancel positional movement
        if (from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ()) {
            event.setTo(new Location(from.getWorld(), from.getX(), from.getY(), from.getZ(), to.getYaw(), to.getPitch()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (freezeService.isFrozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (freezeService.isFrozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (freezeService.isFrozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player && freezeService.isFrozen(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDropItem(PlayerDropItemEvent event) {
        if (freezeService.isFrozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player && freezeService.isFrozen(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (!freezeService.isFrozen(player)) return;

        String command = event.getMessage().toLowerCase(Locale.ROOT).split(" ")[0];
        List<String> allowed = getAllowedCommands();

        if (!allowed.contains(command)) {
            event.setCancelled(true);
            plugin.getMessageService().send(player, "players.freeze.command-blocked");
        }
    }

    private List<String> getAllowedCommands() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("player-management");
        if (config != null) {
            List<String> list = config.getStringList("player-management.freeze.allowed-commands");
            if (list != null && !list.isEmpty()) {
                return list;
            }
        }
        return List.of("/helpop", "/msg", "/r", "/reply", "/w", "/tell");
    }
}
