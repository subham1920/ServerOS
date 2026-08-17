package net.serveros.modules.utilities.gui;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.utilities.model.TypedGameRule;
import net.serveros.modules.utilities.service.GameRuleService;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 45-slot paginated GUI for inspecting and toggling Paper/Bukkit GameRules.
 */
public class GamerulesGui {

    private static final int PAGE_SIZE = 21; // 3 rows of 7 items (slots 10..16, 19..25, 28..34)
    private static final int[] CONTENT_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final ServerOSPlugin plugin;
    private final GameRuleService gameRuleService;
    private Consumer<Player> backHandler;

    public GamerulesGui(ServerOSPlugin plugin, GameRuleService gameRuleService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.gameRuleService = Objects.requireNonNull(gameRuleService, "gameRuleService cannot be null");
    }

    public void init(Consumer<Player> backHandler) {
        this.backHandler = backHandler;
    }

    public void open(Player player, World world, int page) {
        World targetWorld = (world != null) ? world : player.getWorld();
        List<TypedGameRule<?>> rules = gameRuleService.getAllRules();

        int totalPages = Math.max(1, (int) Math.ceil((double) rules.size() / PAGE_SIZE));
        int currentPage = Math.max(0, Math.min(page, totalPages - 1));

        Gui gui = new Gui(plugin.getMessageService().parse("<gradient:#00c6ff:#0072ff><bold>GameRules Management</bold></gradient> (Pg. " + (currentPage + 1) + "/" + totalPages + ")"), 5);

        ItemStack border = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta borderMeta = border.getItemMeta();
        if (borderMeta != null) {
            borderMeta.displayName(Component.empty());
            border.setItemMeta(borderMeta);
        }
        for (int i = 0; i < 45; i++) {
            gui.setButton(i, GuiButton.of(border));
        }

        int startIndex = currentPage * PAGE_SIZE;
        int endIndex = Math.min(startIndex + PAGE_SIZE, rules.size());

        for (int i = startIndex; i < endIndex; i++) {
            TypedGameRule<?> rule = rules.get(i);
            int slot = CONTENT_SLOTS[i - startIndex];
            gui.setButton(slot, createGameRuleButton(rule, targetWorld, player, currentPage));
        }

        // Previous Page (Slot 38)
        if (currentPage > 0) {
            ItemStack prev = new ItemStack(Material.ARROW);
            ItemMeta pMeta = prev.getItemMeta();
            if (pMeta != null) {
                pMeta.displayName(plugin.getMessageService().parse("<yellow>« Previous Page (" + currentPage + ")</yellow>"));
                prev.setItemMeta(pMeta);
            }
            gui.setButton(38, GuiButton.of(prev, ctx -> open(ctx.player(), targetWorld, currentPage - 1)));
        }

        // Next Page (Slot 42)
        if (currentPage < totalPages - 1) {
            ItemStack next = new ItemStack(Material.ARROW);
            ItemMeta nMeta = next.getItemMeta();
            if (nMeta != null) {
                nMeta.displayName(plugin.getMessageService().parse("<yellow>Next Page (" + (currentPage + 2) + ") »</yellow>"));
                next.setItemMeta(nMeta);
            }
            gui.setButton(42, GuiButton.of(next, ctx -> open(ctx.player(), targetWorld, currentPage + 1)));
        }

        // Back Button (Slot 40)
        ItemStack backItem = new ItemStack(Material.OAK_DOOR);
        ItemMeta backMeta = backItem.getItemMeta();
        if (backMeta != null) {
            backMeta.displayName(plugin.getMessageService().parse("<red>« Back to Utilities</red>"));
            backItem.setItemMeta(backMeta);
        }
        gui.setButton(40, GuiButton.of(backItem, ctx -> {
            if (backHandler != null) {
                backHandler.accept(ctx.player());
            } else {
                ctx.player().closeInventory();
            }
        }));

        gui.open(player);
    }

    private <T> GuiButton createGameRuleButton(TypedGameRule<T> rule, World world, Player player, int page) {
        T value = gameRuleService.getValue(world, rule);
        Material mat = rule.isBoolean()
                ? (Boolean.TRUE.equals(value) ? Material.LIME_CONCRETE : Material.RED_CONCRETE)
                : Material.REPEATER;

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMessageService().parse("<yellow><bold>" + rule.name() + "</bold></yellow>"));
            List<Component> lore = new ArrayList<>();
            lore.add(plugin.getMessageService().parse("<gray>Category: <white>" + rule.category() + "</white></gray>"));
            lore.add(plugin.getMessageService().parse("<gray>World: <white>" + world.getName() + "</white></gray>"));
            lore.add(plugin.getMessageService().parse("<gray>Type: <white>" + rule.type().getSimpleName() + "</white></gray>"));
            lore.add(plugin.getMessageService().parse("<gray>Current Value: <yellow><bold>" + value + "</bold></yellow></gray>"));
            lore.add(Component.empty());
            if (rule.isBoolean()) {
                lore.add(plugin.getMessageService().parse("<yellow>▶ Click to toggle</yellow>"));
            } else {
                lore.add(plugin.getMessageService().parse("<yellow>Use </yellow><white>/gamerule " + rule.name() + " <value></white><yellow> to change</yellow>"));
            }
            meta.lore(lore);
            item.setItemMeta(meta);
        }

        return GuiButton.of(item, ctx -> {
            if (rule.isBoolean()) {
                @SuppressWarnings("unchecked")
                TypedGameRule<Boolean> boolRule = (TypedGameRule<Boolean>) rule;
                boolean updated = gameRuleService.toggleBooleanRule(world, boolRule);
                ctx.player().sendMessage(plugin.getMessageService().parse(
                        "<green>Set gamerule <yellow>" + rule.name() + "</yellow> to <yellow>" + updated + "</yellow> in world <yellow>" + world.getName() + "</yellow>.</green>"
                ));
                open(ctx.player(), world, page);
            } else {
                ctx.player().sendMessage(plugin.getMessageService().parse(
                        "<yellow>To modify numeric gamerule <white>" + rule.name() + "</white>, run: <white>/gamerule " + rule.name() + " <value></white></yellow>"
                ));
            }
        });
    }
}
