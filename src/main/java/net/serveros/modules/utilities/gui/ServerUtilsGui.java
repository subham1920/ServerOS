package net.serveros.modules.utilities.gui;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Objects;

/**
 * 45-slot central administrative hub GUI for Server Utilities.
 */
public class ServerUtilsGui {

    private final ServerOSPlugin plugin;
    private final TimeWeatherGui timeWeatherGui;
    private final DifficultyGui difficultyGui;
    private final GamerulesGui gamerulesGui;
    private final MaintenanceSettingsGui maintenanceGui;
    private final RestartConfirmGui restartGui;
    private final ServerDiagnosticsGui diagnosticsGui;
    private final WorldInfoGui worldInfoGui;

    public ServerUtilsGui(
            ServerOSPlugin plugin,
            TimeWeatherGui timeWeatherGui,
            DifficultyGui difficultyGui,
            GamerulesGui gamerulesGui,
            MaintenanceSettingsGui maintenanceGui,
            RestartConfirmGui restartGui,
            ServerDiagnosticsGui diagnosticsGui,
            WorldInfoGui worldInfoGui
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.timeWeatherGui = Objects.requireNonNull(timeWeatherGui, "timeWeatherGui cannot be null");
        this.difficultyGui = Objects.requireNonNull(difficultyGui, "difficultyGui cannot be null");
        this.gamerulesGui = Objects.requireNonNull(gamerulesGui, "gamerulesGui cannot be null");
        this.maintenanceGui = Objects.requireNonNull(maintenanceGui, "maintenanceGui cannot be null");
        this.restartGui = Objects.requireNonNull(restartGui, "restartGui cannot be null");
        this.diagnosticsGui = Objects.requireNonNull(diagnosticsGui, "diagnosticsGui cannot be null");
        this.worldInfoGui = Objects.requireNonNull(worldInfoGui, "worldInfoGui cannot be null");

        // Wire back handlers
        this.timeWeatherGui.init(this::open);
        this.difficultyGui.init(this::open);
        this.gamerulesGui.init(this::open);
        this.maintenanceGui.init(this::open);
        this.restartGui.init(this::open);
        this.diagnosticsGui.init(this::open);
        this.worldInfoGui.init(this::open);
    }

    public void open(Player player) {
        ConfigFile cfgFile = (plugin.getConfigurationService() != null) ? plugin.getConfigurationService().getModuleConfig("server-utilities") : null;
        ServerUtilityConfig config = ServerUtilityConfig.loadFrom(cfgFile);

        Gui gui = new Gui(plugin.getMessageService().parse(config.hubTitle()), 5);

        ItemStack border = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta borderMeta = border.getItemMeta();
        if (borderMeta != null) {
            borderMeta.displayName(Component.empty());
            border.setItemMeta(borderMeta);
        }
        for (int i = 0; i < 45; i++) {
            gui.setButton(i, GuiButton.of(border));
        }

        // Slot 11: Time & Weather
        ItemStack twItem = new ItemStack(Material.CLOCK);
        ItemMeta twMeta = twItem.getItemMeta();
        if (twMeta != null) {
            twMeta.displayName(plugin.getMessageService().parse("<yellow><bold>Time & Weather Control</bold></yellow>"));
            twMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Adjust time of day, ticks, and weather patterns.</gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Click to manage environment</yellow>")
            ));
            twItem.setItemMeta(twMeta);
        }
        gui.setButton(11, GuiButton.of(twItem, ctx -> timeWeatherGui.open(ctx.player(), ctx.player().getWorld())));

        // Slot 13: Difficulty
        ItemStack diffItem = new ItemStack(Material.IRON_SWORD);
        ItemMeta diffMeta = diffItem.getItemMeta();
        if (diffMeta != null) {
            diffMeta.displayName(plugin.getMessageService().parse("<gold><bold>World Difficulty</bold></gold>"));
            diffMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Configure difficulty mode per world dimension.</gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Click to select difficulty</yellow>")
            ));
            diffItem.setItemMeta(diffMeta);
        }
        gui.setButton(13, GuiButton.of(diffItem, ctx -> difficultyGui.open(ctx.player(), ctx.player().getWorld())));

        // Slot 15: GameRules
        ItemStack grItem = new ItemStack(Material.REPEATER);
        ItemMeta grMeta = grItem.getItemMeta();
        if (grMeta != null) {
            grMeta.displayName(plugin.getMessageService().parse("<aqua><bold>GameRules Management</bold></aqua>"));
            grMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Inspect and toggle typed Paper/Bukkit gamerules.</gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Click to configure gamerules</yellow>")
            ));
            grItem.setItemMeta(grMeta);
        }
        gui.setButton(15, GuiButton.of(grItem, ctx -> gamerulesGui.open(ctx.player(), ctx.player().getWorld(), 0)));

        // Slot 20: Broadcast Info / Quick Prompt
        ItemStack bcItem = new ItemStack(Material.BELL);
        ItemMeta bcMeta = bcItem.getItemMeta();
        if (bcMeta != null) {
            bcMeta.displayName(plugin.getMessageService().parse("<light_purple><bold>Global Broadcast</bold></light_purple>"));
            bcMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Send announcements with formatted MiniMessage text.</gray>"),
                    plugin.getMessageService().parse("<gray>Usage: <white>/broadcast <message></white></gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Use /broadcast in chat</yellow>")
            ));
            bcItem.setItemMeta(bcMeta);
        }
        gui.setButton(20, GuiButton.of(bcItem));

        // Slot 22: Maintenance Mode
        ItemStack maintItem = new ItemStack(Material.REDSTONE_LAMP);
        ItemMeta mMeta = maintItem.getItemMeta();
        if (mMeta != null) {
            mMeta.displayName(plugin.getMessageService().parse("<red><bold>Maintenance Mode</bold></red>"));
            mMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Enable lockdown and restrict public joins.</gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Click to manage maintenance</yellow>")
            ));
            maintItem.setItemMeta(mMeta);
        }
        gui.setButton(22, GuiButton.of(maintItem, ctx -> maintenanceGui.open(ctx.player())));

        // Slot 24: Server Lifecycle / Restart
        ItemStack lifeItem = new ItemStack(Material.TNT);
        ItemMeta lMeta = lifeItem.getItemMeta();
        if (lMeta != null) {
            lMeta.displayName(plugin.getMessageService().parse("<dark_red><bold>Restart & Lifecycle</bold></dark_red>"));
            lMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Schedule graceful server restarts and shutdowns.</gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Click to open lifecycle scheduler</yellow>")
            ));
            lifeItem.setItemMeta(lMeta);
        }
        gui.setButton(24, GuiButton.of(lifeItem, ctx -> restartGui.open(ctx.player())));

        // Slot 30: Diagnostics
        ItemStack diagItem = new ItemStack(Material.COMPARATOR);
        ItemMeta dMeta = diagItem.getItemMeta();
        if (dMeta != null) {
            dMeta.displayName(plugin.getMessageService().parse("<green><bold>Server Diagnostics</bold></green>"));
            dMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>View rolling TPS, MSPT, JVM RAM, and threads.</gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Click to view diagnostics</yellow>")
            ));
            diagItem.setItemMeta(dMeta);
        }
        gui.setButton(30, GuiButton.of(diagItem, ctx -> diagnosticsGui.open(ctx.player(), false)));

        // Slot 32: World Info
        ItemStack worldItem = new ItemStack(Material.MAP);
        ItemMeta wMeta = worldItem.getItemMeta();
        if (wMeta != null) {
            wMeta.displayName(plugin.getMessageService().parse("<blue><bold>World Information</bold></blue>"));
            wMeta.lore(List.of(
                    plugin.getMessageService().parse("<gray>Inspect environment, chunks, spawn point, and bounds.</gray>"),
                    Component.empty(),
                    plugin.getMessageService().parse("<yellow>▶ Click to inspect current world</yellow>")
            ));
            worldItem.setItemMeta(wMeta);
        }
        gui.setButton(32, GuiButton.of(worldItem, ctx -> worldInfoGui.open(ctx.player(), ctx.player().getWorld())));

        // Slot 40: Close Button
        ItemStack closeItem = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = closeItem.getItemMeta();
        if (closeMeta != null) {
            closeMeta.displayName(plugin.getMessageService().parse("<red>Close Menu</red>"));
            closeItem.setItemMeta(closeMeta);
        }
        gui.setButton(40, GuiButton.of(closeItem, ctx -> ctx.player().closeInventory()));

        gui.open(player);
    }

    public TimeWeatherGui getTimeWeatherGui() {
        return timeWeatherGui;
    }

    public DifficultyGui getDifficultyGui() {
        return difficultyGui;
    }

    public GamerulesGui getGamerulesGui() {
        return gamerulesGui;
    }

    public MaintenanceSettingsGui getMaintenanceGui() {
        return maintenanceGui;
    }

    public RestartConfirmGui getRestartGui() {
        return restartGui;
    }

    public ServerDiagnosticsGui getDiagnosticsGui() {
        return diagnosticsGui;
    }

    public WorldInfoGui getWorldInfoGui() {
        return worldInfoGui;
    }
}
