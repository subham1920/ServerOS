package net.serveros.modules.utilities.gui;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.utilities.service.TimeService;
import net.serveros.modules.utilities.service.WeatherService;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 27-slot GUI for managing world time presets and weather conditions.
 */
public class TimeWeatherGui {

    private final ServerOSPlugin plugin;
    private final TimeService timeService;
    private final WeatherService weatherService;
    private Consumer<Player> backHandler;

    public TimeWeatherGui(ServerOSPlugin plugin, TimeService timeService, WeatherService weatherService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.timeService = Objects.requireNonNull(timeService, "timeService cannot be null");
        this.weatherService = Objects.requireNonNull(weatherService, "weatherService cannot be null");
    }

    public void init(Consumer<Player> backHandler) {
        this.backHandler = backHandler;
    }

    public void open(Player player, World world) {
        World targetWorld = (world != null) ? world : player.getWorld();
        Gui gui = new Gui(plugin.getMessageService().parse("<gradient:#00c6ff:#0072ff><bold>Time & Weather Control</bold></gradient>"), 3);

        ItemStack border = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta borderMeta = border.getItemMeta();
        if (borderMeta != null) {
            borderMeta.displayName(Component.empty());
            border.setItemMeta(borderMeta);
        }
        for (int i = 0; i < 27; i++) {
            gui.setButton(i, GuiButton.of(border));
        }

        // Time Presets (Row 1: Slots 10, 11, 12, 14, 15, 16)
        gui.setButton(10, createTimeButton(Material.SUNFLOWER, "<yellow><bold>Morning / Day</bold></yellow>", 1000L, targetWorld));
        gui.setButton(11, createTimeButton(Material.GLOWSTONE_DUST, "<gold><bold>Noon</bold></gold>", 6000L, targetWorld));
        gui.setButton(12, createTimeButton(Material.ORANGE_TULIP, "<gold><bold>Sunset</bold></gold>", 12000L, targetWorld));
        gui.setButton(14, createTimeButton(Material.LAPIS_LAZULI, "<blue><bold>Night</bold></blue>", 13000L, targetWorld));
        gui.setButton(15, createTimeButton(Material.OBSIDIAN, "<dark_purple><bold>Midnight</bold></dark_purple>", 18000L, targetWorld));
        gui.setButton(16, createTimeButton(Material.END_ROD, "<yellow><bold>Sunrise</bold></yellow>", 23000L, targetWorld));

        // Weather Presets (Row 2: Slots 19, 21, 23)
        gui.setButton(19, createWeatherButton(Material.DAYLIGHT_DETECTOR, "<yellow><bold>Clear / Sunny</bold></yellow>", WeatherService.WeatherType.CLEAR, targetWorld));
        gui.setButton(21, createWeatherButton(Material.WATER_BUCKET, "<aqua><bold>Rain</bold></aqua>", WeatherService.WeatherType.RAIN, targetWorld));
        gui.setButton(23, createWeatherButton(Material.LIGHTNING_ROD, "<dark_purple><bold>Thunderstorm</bold></dark_purple>", WeatherService.WeatherType.STORM, targetWorld));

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

    private GuiButton createTimeButton(Material mat, String name, long ticks, World world) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMessageService().parse(name));
            meta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Target World: <white>" + world.getName() + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>Ticks: <yellow>" + ticks + "</yellow></gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Click to set time</yellow>")
            ));
            item.setItemMeta(meta);
        }
        return GuiButton.of(item, ctx -> {
            timeService.setTime(world, ticks);
            ctx.player().sendMessage(plugin.getMessageService().parse(
                    "<green>Set time in world <yellow>" + world.getName() + "</yellow> to <yellow>" + ticks + " ticks</yellow>.</green>"
            ));
            open(ctx.player(), world);
        });
    }

    private GuiButton createWeatherButton(Material mat, String name, WeatherService.WeatherType type, World world) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMessageService().parse(name));
            meta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Target World: <white>" + world.getName() + "</white></gray>"),
                    plugin.getMessageService().parse("<gray>Condition: <yellow>" + type.getDisplayName() + "</yellow></gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Click to set weather (10m)</yellow>")
            ));
            item.setItemMeta(meta);
        }
        return GuiButton.of(item, ctx -> {
            weatherService.setWeather(world, type, 600);
            ctx.player().sendMessage(plugin.getMessageService().parse(
                    "<green>Set weather in world <yellow>" + world.getName() + "</yellow> to <yellow>" + type.getDisplayName() + "</yellow>.</green>"
            ));
            open(ctx.player(), world);
        });
    }
}
