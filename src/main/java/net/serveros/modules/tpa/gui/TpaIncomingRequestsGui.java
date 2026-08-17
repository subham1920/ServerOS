package net.serveros.modules.tpa.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.tpa.model.TpaRequest;
import net.serveros.modules.tpa.model.TpaType;
import net.serveros.modules.tpa.service.TpaService;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Paginated GUI displaying incoming TPA requests with interactive accept and deny actions.
 */
public class TpaIncomingRequestsGui {

    private static final List<Integer> CONTENT_SLOTS = List.of(
            0, 1, 2, 3, 4, 5, 6, 7, 8,
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            18, 19, 20, 21, 22, 23, 24, 25, 26,
            27, 28, 29, 30, 31, 32, 33, 34, 35,
            36, 37, 38, 39, 40, 41, 42, 43, 44
    );

    private final ServerOSPlugin plugin;
    private final TpaService tpaService;

    public TpaIncomingRequestsGui(ServerOSPlugin plugin, TpaService tpaService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.tpaService = Objects.requireNonNull(tpaService, "tpaService cannot be null");
    }

    public void open(Player viewer, int page) {
        List<TpaRequest> incoming = tpaService.getIncomingRequests(viewer.getUniqueId());

        int pageSize = CONTENT_SLOTS.size();
        int total = incoming.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / pageSize));
        int currentPage = Math.max(0, Math.min(page, totalPages - 1));

        Component title = Component.text("Incoming Teleport Requests (" + (currentPage + 1) + "/" + totalPages + ")", NamedTextColor.DARK_AQUA);
        Gui gui = new Gui(title, 6);

        int startIndex = currentPage * pageSize;
        int endIndex = Math.min(startIndex + pageSize, total);

        for (int i = startIndex; i < endIndex; i++) {
            TpaRequest request = incoming.get(i);
            int slot = CONTENT_SLOTS.get(i - startIndex);

            ItemStack skull = createRequestItem(request);
            gui.setButton(slot, GuiButton.of(skull, ctx -> {
                if (ctx.clickType().isRightClick()) {
                    tpaService.denyRequest(viewer, request.getRequesterUuid());
                    open(viewer, currentPage);
                } else if (ctx.clickType().isLeftClick()) {
                    viewer.closeInventory();
                    tpaService.acceptRequest(viewer, request.getRequesterUuid());
                }
            }));
        }

        // Control bar (slots 45..53)
        if (currentPage > 0) {
            ItemStack prev = createControlItem(Material.ARROW, "<aqua>« Previous Page</aqua>");
            gui.setButton(45, GuiButton.of(prev, ctx -> open(viewer, currentPage - 1)));
        }

        ItemStack info = createControlItem(
                Material.BOOK,
                "<gold>Incoming Requests</gold>",
                "<gray>Pending: <white>" + total + "</white></gray>",
                "<gray>Page: <white>" + (currentPage + 1) + "/" + totalPages + "</white></gray>"
        );
        gui.setButton(49, GuiButton.of(info));

        if (currentPage < totalPages - 1) {
            ItemStack next = createControlItem(Material.ARROW, "<aqua>Next Page »</aqua>");
            gui.setButton(53, GuiButton.of(next, ctx -> open(viewer, currentPage + 1)));
        }

        ItemStack close = createControlItem(Material.BARRIER, "<red>Close Menu</red>");
        gui.setButton(48, GuiButton.of(close, ctx -> viewer.closeInventory()));

        plugin.getGuiService().openGui(viewer, gui);
    }

    private ItemStack createRequestItem(TpaRequest request) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        if (meta != null) {
            @SuppressWarnings("deprecation")
            OfflinePlayer requester = plugin.getServer().getOfflinePlayer(request.getRequesterUuid());
            meta.setOwningPlayer(requester);
            meta.displayName(Component.text(request.getRequesterName(), NamedTextColor.GOLD));

            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            if (request.getType() == TpaType.TO_PLAYER) {
                lore.add(Component.text("Intent: Wants to teleport TO you", NamedTextColor.YELLOW));
            } else {
                lore.add(Component.text("Intent: Wants you to teleport THERE", NamedTextColor.LIGHT_PURPLE));
            }
            lore.add(Component.text("Expires in: " + request.getRemainingSeconds() + "s", NamedTextColor.GRAY));
            lore.add(Component.empty());
            lore.add(Component.text("▶ Left-Click to ACCEPT", NamedTextColor.GREEN));
            lore.add(Component.text("✖ Right-Click to DENY", NamedTextColor.RED));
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
}
