package net.serveros.modules.utilities.gui;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.utilities.service.DifficultyService;
import org.bukkit.Difficulty;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 27-slot GUI for managing world difficulty.
 */
public class DifficultyGui {

    private final ServerOSPlugin plugin;
    private final DifficultyService difficultyService;
    private Consumer<Player> backHandler;

    public DifficultyGui(ServerOSPlugin plugin, DifficultyService difficultyService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.difficultyService = Objects.requireNonNull(difficultyService, "difficultyService cannot be null");
    }

    public void init(Consumer<Player> backHandler) {
        this.backHandler = backHandler;
    }

    public void open(Player player, World world) {
        World targetWorld = (world != null) ? world : player.getWorld();
        Difficulty current = difficultyService.getDifficulty(targetWorld);

        Gui gui = new Gui(plugin.getMessageService().parse("<gradient:#00c6ff:#0072ff><bold>World Difficulty</bold></gradient>"), 3);

        ItemStack border = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta borderMeta = border.getItemMeta();
        if (borderMeta != null) {
            borderMeta.displayName(Component.empty());
            border.setItemMeta(borderMeta);
        }
        for (int i = 0; i < 27; i++) {
            gui.setButton(i, GuiButton.of(border));
        }

        gui.setButton(10, createDifficultyButton(Material.LIME_DYE, Difficulty.PEACEFUL, targetWorld, current));
        gui.setButton(12, createDifficultyButton(Material.LIGHT_BLUE_DYE, Difficulty.EASY, targetWorld, current));
        gui.setButton(14, createDifficultyButton(Material.ORANGE_DYE, Difficulty.NORMAL, targetWorld, current));
        gui.setButton(16, createDifficultyButton(Material.RED_DYE, Difficulty.HARD, targetWorld, current));

        // Back Button (Slot 22)
        ItemStack backItem = new ItemStack(Material.ARROW);
        ItemMeta backMeta = backItem.getItemMeta();
        if (backMeta != null) {
            backMeta.displayName(plugin.getMessageService().parse("<red>« Back to Utilities</red>"));
            backItem.setItemMeta(backMeta);
        }
        gui.setButton(22, GuiButton.of(backItem, ctx -> {
            if (backHandler != null) {
                backHandler.accept(ctx.player());
            } else {
                ctx.player().closeInventory();
            }
        }));

        gui.open(player);
    }

    private GuiButton createDifficultyButton(Material mat, Difficulty diff, World world, Difficulty current) {
        boolean isSelected = (diff == current);
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMessageService().parse((isSelected ? "<green><bold>✔ " : "<yellow>") + diff.name() + (isSelected ? "</bold></green>" : "</yellow>")));
            meta.lore(List.of(
                    plugin.getMessageService().parse("<gray>World: <white>" + world.getName() + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>Status: " + (isSelected ? "<green><bold>ACTIVE</bold></green>" : "<dark_gray>Inactive</dark_gray>") + "</gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse(isSelected ? "<green>Currently selected difficulty</green>" : "<yellow>▶ Click to select " + diff.name() + "</yellow>")
            ));
            item.setItemMeta(meta);
        }
        return GuiButton.of(item, ctx -> {
            difficultyService.setDifficulty(world, diff);
            ctx.player().sendMessage(plugin.getMessageService().parse(
                    "<green>Set difficulty of world <yellow>" + world.getName() + "</yellow> to <yellow>" + diff.name() + "</yellow>.</green>"
            ));
            open(ctx.player(), world);
        });
    }
}
