package net.serveros.modules.players.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.core.util.TextUtils;
import net.serveros.modules.players.punishment.model.ModerationResult;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.model.PunishmentType;
import net.serveros.modules.players.punishment.service.PunishmentService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Paginated GUI displaying historical and active punishment records for a target player.
 */
public class PunishmentHistoryGui {

    private static final List<Integer> CONTENT_SLOTS = List.of(
            0, 1, 2, 3, 4, 5, 6, 7, 8,
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            18, 19, 20, 21, 22, 23, 24, 25, 26,
            27, 28, 29, 30, 31, 32, 33, 34, 35,
            36, 37, 38, 39, 40, 41, 42, 43, 44
    );

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private final ServerOSPlugin plugin;
    private final PunishmentService punishmentService;
    private final ConfirmActionGui confirmActionGui;

    public PunishmentHistoryGui(ServerOSPlugin plugin, PunishmentService punishmentService, ConfirmActionGui confirmActionGui) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.punishmentService = Objects.requireNonNull(punishmentService, "punishmentService cannot be null");
        this.confirmActionGui = Objects.requireNonNull(confirmActionGui, "confirmActionGui cannot be null");
    }

    public void open(Player viewer, UUID targetUuid, String targetName, int page) {
        punishmentService.loadPunishments(targetUuid).thenAccept(punishments -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                int pageSize = CONTENT_SLOTS.size();
                int total = punishments.size();
                int totalPages = Math.max(1, (int) Math.ceil((double) total / pageSize));
                int currentPage = Math.max(0, Math.min(page, totalPages - 1));

                Component title = Component.text("History: " + targetName + " (" + (currentPage + 1) + "/" + totalPages + ")", NamedTextColor.GOLD);
                Gui gui = new Gui(title, 6);

                int startIndex = currentPage * pageSize;
                int endIndex = Math.min(startIndex + pageSize, total);

                for (int i = startIndex; i < endIndex; i++) {
                    Punishment p = punishments.get(i);
                    int slot = CONTENT_SLOTS.get(i - startIndex);

                    ItemStack item = createPunishmentItem(p);
                    gui.setButton(slot, GuiButton.of(item, ctx -> {
                        if (ctx.clickType().isRightClick() && p.isEffective()) {
                            confirmActionGui.open(
                                    viewer,
                                    "Revoke " + p.type().name(),
                                    targetName,
                                    "Revoke active " + p.type().name() + " for " + targetName,
                                    () -> punishmentService.revokePunishment(viewer, targetUuid, p.type(), "Revoked via History GUI")
                                            .thenAccept(res -> {
                                                if (res == ModerationResult.SUCCESS) {
                                                    plugin.getMessageService().send(viewer, "players.revoke.success",
                                                            PlaceholderRegistry.of("type", p.type().name()),
                                                            PlaceholderRegistry.of("player", targetName)
                                                    );
                                                }
                                                open(viewer, targetUuid, targetName, currentPage);
                                            }),
                                    () -> open(viewer, targetUuid, targetName, currentPage)
                            );
                        }
                    }));
                }

                // Controls (slots 45..53)
                if (currentPage > 0) {
                    ItemStack prev = createItem(Material.ARROW, "<aqua>« Previous Page</aqua>");
                    gui.setButton(45, GuiButton.of(prev, ctx -> open(viewer, targetUuid, targetName, currentPage - 1)));
                }

                ItemStack info = createItem(
                        Material.BOOK,
                        "<gold><bold>Punishment Summary</bold></gold>",
                        "<gray>Total Records: <white>" + total + "</white></gray>",
                        "<gray>Page: <white>" + (currentPage + 1) + "/" + totalPages + "</white></gray>"
                );
                gui.setButton(49, GuiButton.of(info));

                ItemStack close = createItem(Material.BARRIER, "<red>Close Menu</red>");
                gui.setButton(48, GuiButton.of(close, ctx -> viewer.closeInventory()));

                if (currentPage < totalPages - 1) {
                    ItemStack next = createItem(Material.ARROW, "<aqua>Next Page »</aqua>");
                    gui.setButton(53, GuiButton.of(next, ctx -> open(viewer, targetUuid, targetName, currentPage + 1)));
                }

                plugin.getGuiService().openGui(viewer, gui);
            });
        });
    }

    private ItemStack createPunishmentItem(Punishment p) {
        Material icon = switch (p.type()) {
            case BAN, TEMP_BAN -> Material.RED_CONCRETE;
            case MUTE, TEMP_MUTE -> Material.ORANGE_CONCRETE;
            case FREEZE -> Material.PACKED_ICE;
            case KICK -> Material.IRON_DOOR;
            case WARN -> Material.PAPER;
        };

        ItemStack item = new ItemStack(icon);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String color = p.isEffective() ? "<red>" : "<gray>";
            meta.displayName(plugin.getMessageService().parseRaw(color + "<bold>" + p.type().name() + "</bold></color>"));

            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            lore.add(plugin.getMessageService().parseRaw("<gray>Reason: <white>" + p.reason() + "</white></gray>"));
            lore.add(plugin.getMessageService().parseRaw("<gray>Issued by: <gold>" + p.actorName() + "</gold></gray>"));
            lore.add(plugin.getMessageService().parseRaw("<gray>Date: <white>" + DATE_FORMAT.format(new Date(p.issuedAt())) + "</white></gray>"));

            if (p.type().isRestrictive()) {
                if (p.isPermanent()) {
                    lore.add(plugin.getMessageService().parseRaw("<gray>Duration: <red>Permanent</red></gray>"));
                } else {
                    lore.add(plugin.getMessageService().parseRaw("<gray>Expires: <white>" + DATE_FORMAT.format(new Date(p.expiresAt())) + "</white></gray>"));
                }
            }

            lore.add(Component.empty());
            if (p.isEffective()) {
                lore.add(plugin.getMessageService().parseRaw("<red>● ACTIVE RESTRICTION</red>"));
                lore.add(plugin.getMessageService().parseRaw("<yellow>▶ Right-Click to Revoke</yellow>"));
            } else if (!p.active()) {
                lore.add(plugin.getMessageService().parseRaw("<green>✔ REVOKED</green>"));
                if (p.revokedReason() != null) {
                    lore.add(plugin.getMessageService().parseRaw("<dark_gray>Reason: " + p.revokedReason() + "</dark_gray>"));
                }
            } else if (p.isExpired()) {
                lore.add(plugin.getMessageService().parseRaw("<gray>✔ EXPIRED</gray>"));
            }

            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createItem(Material material, String nameMiniMessage, String... loreMiniMessages) {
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
