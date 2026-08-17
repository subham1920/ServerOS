package net.serveros.modules.homes.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.model.HomeStatus;
import net.serveros.modules.homes.service.HomeService;
import net.serveros.modules.homes.service.HomeTeleportService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Paginated GUI displaying player homes with status icons, clearance warnings, and interactive action handlers.
 */
public class HomesGui {

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm");
    private static final List<Integer> DEFAULT_CONTENT_SLOTS = List.of(
            0, 1, 2, 3, 4, 5, 6, 7, 8,
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            18, 19, 20, 21, 22, 23, 24, 25, 26,
            27, 28, 29, 30, 31, 32, 33, 34, 35,
            36, 37, 38, 39, 40, 41, 42, 43, 44
    );

    private final ServerOSPlugin plugin;
    private final HomeService homeService;
    private final HomeTeleportService teleportService;
    private final HomeCreationPrompt creationPrompt;

    public HomesGui(ServerOSPlugin plugin, HomeService homeService, HomeTeleportService teleportService, HomeCreationPrompt creationPrompt) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.homeService = Objects.requireNonNull(homeService, "homeService cannot be null");
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
        this.creationPrompt = Objects.requireNonNull(creationPrompt, "creationPrompt cannot be null");
    }

    /**
     * Opens the Homes GUI for a player (viewing their own homes or an admin target).
     *
     * @param viewer     Player viewing the GUI
     * @param targetUuid Target player UUID whose homes are shown
     * @param page       0-indexed page number
     */
    public void open(Player viewer, UUID targetUuid, int page) {
        boolean isAdminView = !viewer.getUniqueId().equals(targetUuid);

        homeService.getHomes(targetUuid).thenAccept(homesMap -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            List<Home> sortedHomes = new ArrayList<>(homesMap.values());
            sortedHomes.sort(Comparator.comparing(Home::name, String.CASE_INSENSITIVE_ORDER));

            int pageSize = DEFAULT_CONTENT_SLOTS.size();
            int totalHomes = sortedHomes.size();
            int totalPages = Math.max(1, (int) Math.ceil((double) totalHomes / pageSize));
            int currentPage = Math.max(0, Math.min(page, totalPages - 1));

            Component title = isAdminView
                    ? Component.text("Homes: " + getTargetName(targetUuid) + " (" + (currentPage + 1) + "/" + totalPages + ")", NamedTextColor.DARK_AQUA)
                    : Component.text("Your Homes (" + (currentPage + 1) + "/" + totalPages + ")", NamedTextColor.DARK_AQUA);

            Gui gui = new Gui(title, 6);

            // Populate content slots
            int startIndex = currentPage * pageSize;
            int endIndex = Math.min(startIndex + pageSize, totalHomes);

            for (int i = startIndex; i < endIndex; i++) {
                Home home = sortedHomes.get(i);
                int slot = DEFAULT_CONTENT_SLOTS.get(i - startIndex);

                HomeStatus status = teleportService.checkDestinationSafety(home);
                ItemStack item = createHomeItem(home, status);

                gui.setButton(slot, GuiButton.of(item, ctx -> {
                    if (ctx.clickType().isRightClick()) {
                        // Open confirmation modal for deletion
                        HomeConfirmDeleteGui confirmGui = new HomeConfirmDeleteGui(plugin, homeService, this);
                        confirmGui.open(viewer, targetUuid, home, currentPage);
                    } else if (ctx.clickType().isLeftClick()) {
                        viewer.closeInventory();
                        teleportService.startTeleport(viewer, home);
                    }
                }));
            }

            // Bottom control bar (slots 45..53)
            // Previous page
            if (currentPage > 0) {
                ItemStack prevItem = createControlItem(Material.ARROW, "<aqua>« Previous Page</aqua>", "<gray>Go to page " + currentPage + "</gray>");
                gui.setButton(45, GuiButton.of(prevItem, ctx -> open(viewer, targetUuid, currentPage - 1)));
            }

            // Information & limit indicator
            int maxHomes = homeService.getMaxHomes(viewer);
            String limitStr = maxHomes == Integer.MAX_VALUE ? "Unlimited" : String.valueOf(maxHomes);
            ItemStack infoItem = createControlItem(
                    Material.BOOK,
                    "<gold>Homes Summary</gold>",
                    "<gray>Total Homes: <white>" + totalHomes + "</white></gray>",
                    "<gray>Limit: <white>" + limitStr + "</white></gray>",
                    "<gray>Page: <white>" + (currentPage + 1) + " / " + totalPages + "</white></gray>"
            );
            gui.setButton(49, GuiButton.of(infoItem));

            // Create home button (only for self view or admin)
            if (!isAdminView || plugin.getPermissionService().hasPermission(viewer, "serveros.homes.admin.set")) {
                boolean atLimit = !isAdminView && totalHomes >= maxHomes;
                ItemStack createItem = createControlItem(
                        atLimit ? Material.CHARCOAL : Material.NETHER_STAR,
                        atLimit ? "<red>Home Limit Reached</red>" : "<green>+ Create New Home</green>",
                        atLimit ? "<gray>You have reached your maximum limit of " + limitStr + " homes.</gray>"
                                : "<gray>Click to set a home at your current location.</gray>"
                );
                gui.setButton(50, GuiButton.of(createItem, ctx -> {
                    if (atLimit) {
                        plugin.getMessageService().send(viewer, "homes.limit-reached", PlaceholderRegistry.of("limit", limitStr));
                        return;
                    }
                    creationPrompt.startPrompt(viewer);
                }));
            }

            // Next page
            if (currentPage < totalPages - 1) {
                ItemStack nextItem = createControlItem(Material.ARROW, "<aqua>Next Page »</aqua>", "<gray>Go to page " + (currentPage + 2) + "</gray>");
                gui.setButton(53, GuiButton.of(nextItem, ctx -> open(viewer, targetUuid, currentPage + 1)));
            }

            // Close button
            ItemStack closeItem = createControlItem(Material.BARRIER, "<red>Close Menu</red>", "<gray>Click to close this window.</gray>");
            gui.setButton(48, GuiButton.of(closeItem, ctx -> viewer.closeInventory()));

            plugin.getGuiService().openGui(viewer, gui);
        }));
    }

    private ItemStack createHomeItem(Home home, HomeStatus status) {
        Material material;
        Component nameComponent;

        switch (status) {
            case SAFE -> {
                material = Material.RED_BED;
                nameComponent = Component.text(home.name(), NamedTextColor.GREEN, TextDecoration.BOLD);
            }
            case WORLD_UNAVAILABLE -> {
                material = Material.BARRIER;
                nameComponent = Component.text(home.name(), NamedTextColor.RED, TextDecoration.BOLD);
            }
            default -> {
                material = Material.FIRE_CHARGE;
                nameComponent = Component.text(home.name(), NamedTextColor.GOLD, TextDecoration.BOLD);
            }
        }

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(nameComponent);

            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            lore.add(Component.text("World: ", NamedTextColor.GRAY).append(Component.text(home.worldName(), NamedTextColor.WHITE)));
            lore.add(Component.text(String.format("Coords: X: %.1f, Y: %.1f, Z: %.1f", home.x(), home.y(), home.z()), NamedTextColor.GRAY));
            lore.add(Component.text("Created: ", NamedTextColor.GRAY).append(Component.text(DATE_FORMAT.format(new Date(home.createdAt())), NamedTextColor.WHITE)));
            lore.add(Component.empty());

            if (status == HomeStatus.SAFE) {
                lore.add(Component.text("▶ Left-Click: Teleport", NamedTextColor.YELLOW));
            } else if (status == HomeStatus.WORLD_UNAVAILABLE) {
                lore.add(Component.text("✖ World Unavailable", NamedTextColor.RED));
            } else {
                lore.add(Component.text("⚠ Hazard: " + status.name(), NamedTextColor.RED));
            }

            lore.add(Component.text("✖ Right-Click: Delete", NamedTextColor.DARK_RED));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createControlItem(Material material, String nameMiniMessage, String... loreMiniMessages) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMessageService().parseRaw(nameMiniMessage));
            if (loreMiniMessages != null && loreMiniMessages.length > 0) {
                List<Component> lore = new ArrayList<>();
                for (String line : loreMiniMessages) {
                    lore.add(plugin.getMessageService().parseRaw(line));
                }
                meta.lore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private String getTargetName(UUID targetUuid) {
        Player target = plugin.getServer().getPlayer(targetUuid);
        if (target != null) {
            return target.getName();
        }
        return targetUuid.toString().substring(0, 8);
    }
}
