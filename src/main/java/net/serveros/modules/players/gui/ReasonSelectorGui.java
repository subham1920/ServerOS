package net.serveros.modules.players.gui;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.players.punishment.model.PunishmentType;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * GUI allowing staff to choose common preset reasons or enter a custom reason via chat.
 */
public class ReasonSelectorGui implements Listener {

    private final ServerOSPlugin plugin;
    private final Map<UUID, CustomReasonSession> chatSessions = new ConcurrentHashMap<>();

    public ReasonSelectorGui(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    private static class CustomReasonSession {
        final Consumer<String> onReasonProvided;

        CustomReasonSession(Consumer<String> onReasonProvided) {
            this.onReasonProvided = onReasonProvided;
        }
    }

    public void open(
            Player viewer,
            UUID targetUuid,
            String targetName,
            PunishmentType type,
            Consumer<String> onReasonSelected
    ) {
        Component title = Component.text("Select Reason: " + targetName, NamedTextColor.GOLD);
        Gui gui = new Gui(title, 3);

        List<String> presets = getPresetReasons();
        int[] slots = {10, 11, 12, 13, 14};

        for (int i = 0; i < Math.min(presets.size(), slots.length); i++) {
            String reason = presets.get(i);
            int slot = slots[i];

            ItemStack item = createItem(Material.PAPER, "<yellow>" + reason + "</yellow>", "<gray>Click to select this reason.</gray>");
            gui.setButton(slot, GuiButton.of(item, ctx -> onReasonSelected.accept(reason)));
        }

        // Custom Reason Prompt (slot 16)
        ItemStack custom = createItem(Material.WRITABLE_BOOK, "<gold><bold>Custom Reason</bold></gold>", "<gray>Click to type custom reason in chat.</gray>");
        gui.setButton(16, GuiButton.of(custom, ctx -> {
            viewer.closeInventory();
            plugin.getMessageService().send(viewer, "players.prompt.enter-reason");
            chatSessions.put(viewer.getUniqueId(), new CustomReasonSession(onReasonSelected));
        }));

        ItemStack close = createItem(Material.BARRIER, "<red>Cancel</red>");
        gui.setButton(22, GuiButton.of(close, ctx -> viewer.closeInventory()));

        plugin.getGuiService().openGui(viewer, gui);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        CustomReasonSession session = chatSessions.remove(player.getUniqueId());
        if (session == null) return;

        event.setCancelled(true);
        String reason = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();

        if (reason.equalsIgnoreCase("cancel")) {
            plugin.getMessageService().send(player, "players.prompt.cancelled");
            return;
        }

        plugin.getServer().getScheduler().runTask(plugin, () -> session.onReasonProvided.accept(reason));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        chatSessions.remove(event.getPlayer().getUniqueId());
    }

    private List<String> getPresetReasons() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("player-management");
        if (config != null) {
            List<String> list = config.getStringList("player-management.preset-reasons");
            if (list != null && !list.isEmpty()) {
                return list;
            }
        }

        return List.of(
                "Spamming in public chat",
                "Harassment or inappropriate behavior",
                "Cheating, X-Ray, or Unfair Advantage",
                "Griefing or unauthorized modifications",
                "Exploiting bugs or glitches"
        );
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
