package net.serveros.modules.players.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.core.util.TextUtils;
import net.serveros.modules.players.punishment.model.PunishmentType;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * GUI allowing staff to select preset or permanent durations for temporary punishments.
 */
public class DurationSelectorGui {

    private final ServerOSPlugin plugin;

    public DurationSelectorGui(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public void open(
            Player viewer,
            UUID targetUuid,
            String targetName,
            PunishmentType type,
            String reason,
            Consumer<Long> onDurationSelected
    ) {
        Component title = Component.text("Select Duration: " + targetName, NamedTextColor.GOLD);
        Gui gui = new Gui(title, 3);

        // Durations: 15m, 1h, 12h, 1d, 7d, 30d, Permanent
        gui.setButton(10, createDurationButton("15 Minutes", 15 * 60 * 1000L, Material.CLOCK, onDurationSelected));
        gui.setButton(11, createDurationButton("1 Hour", 60 * 60 * 1000L, Material.CLOCK, onDurationSelected));
        gui.setButton(12, createDurationButton("12 Hours", 12 * 60 * 60 * 1000L, Material.CLOCK, onDurationSelected));
        gui.setButton(13, createDurationButton("1 Day", 24 * 60 * 60 * 1000L, Material.CLOCK, onDurationSelected));
        gui.setButton(14, createDurationButton("7 Days", 7 * 24 * 60 * 60 * 1000L, Material.CLOCK, onDurationSelected));
        gui.setButton(15, createDurationButton("30 Days", 30L * 24 * 60 * 60 * 1000L, Material.CLOCK, onDurationSelected));
        gui.setButton(16, createDurationButton("Permanent", -1L, Material.NETHER_STAR, onDurationSelected));

        ItemStack close = createItem(Material.BARRIER, "<red>Cancel</red>");
        gui.setButton(22, GuiButton.of(close, ctx -> viewer.closeInventory()));

        plugin.getGuiService().openGui(viewer, gui);
    }

    private GuiButton createDurationButton(String label, long durationMillis, Material icon, Consumer<Long> consumer) {
        ItemStack item = new ItemStack(icon);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMessageService().parseRaw("<yellow><bold>" + label + "</bold></yellow>"));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            if (durationMillis > 0) {
                lore.add(plugin.getMessageService().parseRaw("<gray>Duration: <white>" + TextUtils.formatDuration(durationMillis) + "</white></gray>"));
            } else {
                lore.add(plugin.getMessageService().parseRaw("<red>Never expires (Permanent)</red>"));
            }
            lore.add(Component.empty());
            lore.add(plugin.getMessageService().parseRaw("<aqua>▶ Click to select</aqua>"));
            meta.lore(lore);
            item.setItemMeta(meta);
        }

        return GuiButton.of(item, ctx -> consumer.accept(durationMillis));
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
