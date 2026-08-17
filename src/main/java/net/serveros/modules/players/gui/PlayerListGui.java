package net.serveros.modules.players.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.core.util.TextUtils;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import net.serveros.modules.players.profile.model.PlayerProfile;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.players.punishment.service.PunishmentService;
import net.serveros.modules.players.utility.service.PlayerUtilityService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Paginated 54-slot browser displaying online players with health, rank, and status flags.
 */
public class PlayerListGui {

    private static final List<Integer> CONTENT_SLOTS = List.of(
            0, 1, 2, 3, 4, 5, 6, 7, 8,
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            18, 19, 20, 21, 22, 23, 24, 25, 26,
            27, 28, 29, 30, 31, 32, 33, 34, 35,
            36, 37, 38, 39, 40, 41, 42, 43, 44
    );

    private final ServerOSPlugin plugin;
    private final PlayerProfileService profileService;
    private final PunishmentService punishmentService;
    private final PlayerFreezeService freezeService;
    private final PlayerUtilityService utilityService;
    private PlayerProfileGui profileGui;

    public PlayerListGui(
            ServerOSPlugin plugin,
            PlayerProfileService profileService,
            PunishmentService punishmentService,
            PlayerFreezeService freezeService,
            PlayerUtilityService utilityService
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.profileService = Objects.requireNonNull(profileService, "profileService cannot be null");
        this.punishmentService = Objects.requireNonNull(punishmentService, "punishmentService cannot be null");
        this.freezeService = Objects.requireNonNull(freezeService, "freezeService cannot be null");
        this.utilityService = Objects.requireNonNull(utilityService, "utilityService cannot be null");
    }

    public void init(PlayerProfileGui profileGui) {
        this.profileGui = Objects.requireNonNull(profileGui, "profileGui cannot be null");
    }

    public void open(Player viewer, int page) {
        List<Player> players = new ArrayList<>(plugin.getServer().getOnlinePlayers());

        int pageSize = CONTENT_SLOTS.size();
        int total = players.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / pageSize));
        int currentPage = Math.max(0, Math.min(page, totalPages - 1));

        Component title = Component.text("Player Browser (" + (currentPage + 1) + "/" + totalPages + ")", NamedTextColor.DARK_AQUA);
        Gui gui = new Gui(title, 6);

        int startIndex = currentPage * pageSize;
        int endIndex = Math.min(startIndex + pageSize, total);

        for (int i = startIndex; i < endIndex; i++) {
            Player target = players.get(i);
            int slot = CONTENT_SLOTS.get(i - startIndex);

            ItemStack skull = createPlayerHead(viewer, target);
            gui.setButton(slot, GuiButton.of(skull, ctx -> {
                profileService.loadProfile(target.getUniqueId()).thenAccept(opt -> {
                    PlayerProfile profile = opt.orElseGet(() -> PlayerProfile.createNew(target.getUniqueId(), target.getName(), "0.0.0.0"));
                    plugin.getServer().getScheduler().runTask(plugin, () -> profileGui.open(viewer, profile));
                });
            }));
        }

        // Control bar (slots 45..53)
        if (currentPage > 0) {
            ItemStack prev = createControlItem(Material.ARROW, "<aqua>« Previous Page</aqua>");
            gui.setButton(45, GuiButton.of(prev, ctx -> open(viewer, currentPage - 1)));
        }

        ItemStack info = createControlItem(
                Material.COMPASS,
                "<gold><bold>Server Overview</bold></gold>",
                "<gray>Online Players: <white>" + total + "</white></gray>",
                "<gray>Page: <white>" + (currentPage + 1) + "/" + totalPages + "</white></gray>"
        );
        gui.setButton(49, GuiButton.of(info));

        ItemStack close = createControlItem(Material.BARRIER, "<red>Close Menu</red>");
        gui.setButton(48, GuiButton.of(close, ctx -> viewer.closeInventory()));

        if (currentPage < totalPages - 1) {
            ItemStack next = createControlItem(Material.ARROW, "<aqua>Next Page »</aqua>");
            gui.setButton(53, GuiButton.of(next, ctx -> open(viewer, currentPage + 1)));
        }

        plugin.getGuiService().openGui(viewer, gui);
    }

    private ItemStack createPlayerHead(Player viewer, Player target) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        if (meta != null) {
            meta.setOwningPlayer(target);
            meta.displayName(plugin.getMessageService().parseRaw("<gold><bold>" + target.getName() + "</bold></gold>"));

            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            lore.add(plugin.getMessageService().parseRaw("<gray>Gamemode: <white>" + target.getGameMode().name() + "</white></gray>"));
            lore.add(plugin.getMessageService().parseRaw("<gray>Health: <red>" + String.format("%.1f/%.1f", target.getHealth(), 20.0) + " ❤</red></gray>"));
            lore.add(plugin.getMessageService().parseRaw("<gray>Ping: <green>" + target.getPing() + "ms</green></gray>"));
            lore.add(Component.empty());

            // Active flags
            List<String> flags = new ArrayList<>();
            if (punishmentService.isMuted(target.getUniqueId())) flags.add("<red>[MUTED]</red>");
            if (freezeService.isFrozen(target)) flags.add("<aqua>[FROZEN]</aqua>");
            if (utilityService.isGodMode(target.getUniqueId())) flags.add("<gold>[GOD]</gold>");
            if (target.isFlying()) flags.add("<yellow>[FLYING]</yellow>");

            if (!flags.isEmpty()) {
                lore.add(plugin.getMessageService().parseRaw("<gray>Flags: " + String.join(" ", flags) + "</gray>"));
                lore.add(Component.empty());
            }

            lore.add(plugin.getMessageService().parseRaw("<yellow>▶ Click to open Player Profile</yellow>"));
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
