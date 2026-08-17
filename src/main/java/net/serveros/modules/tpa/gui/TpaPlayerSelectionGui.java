package net.serveros.modules.tpa.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.tpa.model.TpaType;
import net.serveros.modules.tpa.service.TpaService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Paginated player picker GUI for selecting teleport targets when invoking /tpa or /tpahere without arguments.
 */
public class TpaPlayerSelectionGui {

    private static final List<Integer> CONTENT_SLOTS = List.of(
            0, 1, 2, 3, 4, 5, 6, 7, 8,
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            18, 19, 20, 21, 22, 23, 24, 25, 26,
            27, 28, 29, 30, 31, 32, 33, 34, 35,
            36, 37, 38, 39, 40, 41, 42, 43, 44
    );

    private final ServerOSPlugin plugin;
    private final TpaService tpaService;

    public TpaPlayerSelectionGui(ServerOSPlugin plugin, TpaService tpaService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.tpaService = Objects.requireNonNull(tpaService, "tpaService cannot be null");
    }

    public void open(Player viewer, TpaType type, int page) {
        List<Player> targetPlayers = new ArrayList<>(plugin.getServer().getOnlinePlayers());
        targetPlayers.removeIf(p -> p.getUniqueId().equals(viewer.getUniqueId()));

        int pageSize = CONTENT_SLOTS.size();
        int total = targetPlayers.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / pageSize));
        int currentPage = Math.max(0, Math.min(page, totalPages - 1));

        String titleText = type == TpaType.TO_PLAYER ? "Teleport To Player" : "Teleport Player Here";
        Component title = Component.text(titleText + " (" + (currentPage + 1) + "/" + totalPages + ")", NamedTextColor.DARK_AQUA);

        Gui gui = new Gui(title, 6);

        int startIndex = currentPage * pageSize;
        int endIndex = Math.min(startIndex + pageSize, total);

        for (int i = startIndex; i < endIndex; i++) {
            Player target = targetPlayers.get(i);
            int slot = CONTENT_SLOTS.get(i - startIndex);

            ItemStack skull = createPlayerHead(target, type);
            gui.setButton(slot, GuiButton.of(skull, ctx -> {
                viewer.closeInventory();
                tpaService.createRequest(viewer, target, type);
            }));
        }

        // Control bar (slots 45..53)
        if (currentPage > 0) {
            ItemStack prev = createControlItem(Material.ARROW, "<aqua>« Previous Page</aqua>");
            gui.setButton(45, GuiButton.of(prev, ctx -> open(viewer, type, currentPage - 1)));
        }

        ItemStack info = createControlItem(
                Material.COMPASS,
                "<gold>Online Players</gold>",
                "<gray>Available: <white>" + total + "</white></gray>",
                "<gray>Page: <white>" + (currentPage + 1) + "/" + totalPages + "</white></gray>"
        );
        gui.setButton(49, GuiButton.of(info));

        if (currentPage < totalPages - 1) {
            ItemStack next = createControlItem(Material.ARROW, "<aqua>Next Page »</aqua>");
            gui.setButton(53, GuiButton.of(next, ctx -> open(viewer, type, currentPage + 1)));
        }

        ItemStack close = createControlItem(Material.BARRIER, "<red>Close Menu</red>");
        gui.setButton(48, GuiButton.of(close, ctx -> viewer.closeInventory()));

        plugin.getGuiService().openGui(viewer, gui);
    }

    private ItemStack createPlayerHead(Player player, TpaType type) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        if (meta != null) {
            meta.setOwningPlayer(player);
            meta.displayName(Component.text(player.getName(), NamedTextColor.YELLOW));

            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            lore.add(Component.text("World: ", NamedTextColor.GRAY).append(Component.text(player.getWorld().getName(), NamedTextColor.WHITE)));
            lore.add(Component.empty());
            if (type == TpaType.TO_PLAYER) {
                lore.add(Component.text("▶ Click to request teleport TO " + player.getName(), NamedTextColor.GREEN));
            } else {
                lore.add(Component.text("▶ Click to request " + player.getName() + " teleport HERE", NamedTextColor.LIGHT_PURPLE));
            }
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
