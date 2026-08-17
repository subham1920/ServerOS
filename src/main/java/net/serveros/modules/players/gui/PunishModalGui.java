package net.serveros.modules.players.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.core.util.TextUtils;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.players.punishment.model.ModerationResult;
import net.serveros.modules.players.punishment.model.PunishmentType;
import net.serveros.modules.players.punishment.service.PunishmentService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Visual punishment action selection modal.
 */
public class PunishModalGui {

    private final ServerOSPlugin plugin;
    private final PunishmentService punishmentService;
    private final StaffAuthorityService authorityService;
    private final ReasonSelectorGui reasonSelectorGui;
    private final DurationSelectorGui durationSelectorGui;
    private final ConfirmActionGui confirmActionGui;

    public PunishModalGui(
            ServerOSPlugin plugin,
            PunishmentService punishmentService,
            StaffAuthorityService authorityService,
            ReasonSelectorGui reasonSelectorGui,
            DurationSelectorGui durationSelectorGui,
            ConfirmActionGui confirmActionGui
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.punishmentService = Objects.requireNonNull(punishmentService, "punishmentService cannot be null");
        this.authorityService = Objects.requireNonNull(authorityService, "authorityService cannot be null");
        this.reasonSelectorGui = Objects.requireNonNull(reasonSelectorGui, "reasonSelectorGui cannot be null");
        this.durationSelectorGui = Objects.requireNonNull(durationSelectorGui, "durationSelectorGui cannot be null");
        this.confirmActionGui = Objects.requireNonNull(confirmActionGui, "confirmActionGui cannot be null");
    }

    public void open(Player viewer, UUID targetUuid, String targetName) {
        Component title = Component.text("Punish: " + targetName, NamedTextColor.DARK_RED);
        Gui gui = new Gui(title, 3);

        boolean canPunishAuthority = authorityService.canPunish(viewer, targetUuid);

        // Slot 10: Warn
        boolean canWarn = canPunishAuthority && (plugin.getPermissionService().hasPermission(viewer, "serveros.players.warn") || viewer.isOp());
        gui.setButton(10, createActionButton(Material.YELLOW_CONCRETE, "<yellow><bold>Warn Player</bold></yellow>", canWarn, "Record an official warning", ctx -> {
            reasonSelectorGui.open(viewer, targetUuid, targetName, PunishmentType.WARN, reason -> {
                confirmActionGui.open(viewer, "Warn", targetName, reason, () -> {
                    punishmentService.punish(viewer, targetUuid, targetName, PunishmentType.WARN, reason, -1L).thenAccept(res -> {
                        if (res == ModerationResult.SUCCESS) {
                            plugin.getMessageService().send(viewer, "players.warn.success", PlaceholderRegistry.of("player", targetName));
                        }
                    });
                }, () -> open(viewer, targetUuid, targetName));
            });
        }));

        // Slot 12: Mute
        boolean canMute = canPunishAuthority && (plugin.getPermissionService().hasPermission(viewer, "serveros.players.mute") ||
                plugin.getPermissionService().hasPermission(viewer, "serveros.players.tempmute") || viewer.isOp());
        gui.setButton(12, createActionButton(Material.ORANGE_CONCRETE, "<gold><bold>Mute Player</bold></gold>", canMute, "Silence player from public chat", ctx -> {
            reasonSelectorGui.open(viewer, targetUuid, targetName, PunishmentType.MUTE, reason -> {
                durationSelectorGui.open(viewer, targetUuid, targetName, PunishmentType.MUTE, reason, duration -> {
                    PunishmentType type = (duration > 0) ? PunishmentType.TEMP_MUTE : PunishmentType.MUTE;
                    String durationDesc = (duration > 0) ? TextUtils.formatDuration(duration) : "Permanent";

                    confirmActionGui.open(viewer, type.name(), targetName, reason + " (" + durationDesc + ")", () -> {
                        punishmentService.punish(viewer, targetUuid, targetName, type, reason, duration).thenAccept(res -> {
                            if (res == ModerationResult.SUCCESS) {
                                plugin.getMessageService().send(viewer, "players.mute.success", PlaceholderRegistry.of("player", targetName));
                            }
                        });
                    }, () -> open(viewer, targetUuid, targetName));
                });
            });
        }));

        // Slot 14: Kick
        boolean canKick = canPunishAuthority && (plugin.getPermissionService().hasPermission(viewer, "serveros.players.kick") || viewer.isOp());
        gui.setButton(14, createActionButton(Material.IRON_DOOR, "<gold><bold>Kick Player</bold></gold>", canKick, "Disconnect player from server", ctx -> {
            reasonSelectorGui.open(viewer, targetUuid, targetName, PunishmentType.KICK, reason -> {
                confirmActionGui.open(viewer, "Kick", targetName, reason, () -> {
                    punishmentService.punish(viewer, targetUuid, targetName, PunishmentType.KICK, reason, -1L).thenAccept(res -> {
                        if (res == ModerationResult.SUCCESS) {
                            plugin.getMessageService().send(viewer, "players.kick.success", PlaceholderRegistry.of("player", targetName));
                        }
                    });
                }, () -> open(viewer, targetUuid, targetName));
            });
        }));

        // Slot 16: Ban
        boolean canBan = canPunishAuthority && (plugin.getPermissionService().hasPermission(viewer, "serveros.players.ban") ||
                plugin.getPermissionService().hasPermission(viewer, "serveros.players.tempban") || viewer.isOp());
        gui.setButton(16, createActionButton(Material.RED_CONCRETE, "<red><bold>Ban Player</bold></red>", canBan, "Prevent player from connecting", ctx -> {
            reasonSelectorGui.open(viewer, targetUuid, targetName, PunishmentType.BAN, reason -> {
                durationSelectorGui.open(viewer, targetUuid, targetName, PunishmentType.BAN, reason, duration -> {
                    PunishmentType type = (duration > 0) ? PunishmentType.TEMP_BAN : PunishmentType.BAN;
                    String durationDesc = (duration > 0) ? TextUtils.formatDuration(duration) : "Permanent";

                    confirmActionGui.open(viewer, type.name(), targetName, reason + " (" + durationDesc + ")", () -> {
                        punishmentService.punish(viewer, targetUuid, targetName, type, reason, duration).thenAccept(res -> {
                            if (res == ModerationResult.SUCCESS) {
                                plugin.getMessageService().send(viewer, "players.ban.success", PlaceholderRegistry.of("player", targetName));
                            }
                        });
                    }, () -> open(viewer, targetUuid, targetName));
                });
            });
        }));

        ItemStack close = createItem(Material.BARRIER, "<red>Close</red>");
        gui.setButton(22, GuiButton.of(close, ctx -> viewer.closeInventory()));

        plugin.getGuiService().openGui(viewer, gui);
    }

    private GuiButton createActionButton(Material material, String nameMiniMessage, boolean permitted, String description, java.util.function.Consumer<net.serveros.core.gui.GuiContext> action) {
        if (!permitted) {
            ItemStack locked = new ItemStack(Material.GRAY_DYE);
            ItemMeta meta = locked.getItemMeta();
            if (meta != null) {
                meta.displayName(plugin.getMessageService().parseRaw("<gray><strikethrough>" + nameMiniMessage + "</strikethrough></gray>"));
                List<Component> lore = new ArrayList<>();
                lore.add(Component.empty());
                lore.add(plugin.getMessageService().parseRaw("<red>🔒 You lack permission or staff authority for this action.</red>"));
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
            lore.add(plugin.getMessageService().parseRaw("<yellow>▶ Click to select</yellow>"));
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
