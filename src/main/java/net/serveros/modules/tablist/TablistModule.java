package net.serveros.modules.tablist;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.core.config.ConfigFile;
import net.serveros.modules.ranks.RanksModule;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.staff.StaffModule;
import net.serveros.modules.staff.service.VanishService;
import net.serveros.modules.tablist.adapter.PaperTablistAdapter;
import net.serveros.modules.tablist.adapter.TablistPlatformAdapter;
import net.serveros.modules.tablist.command.TablistCommand;
import net.serveros.modules.tablist.listener.TablistPlayerListener;
import net.serveros.modules.tablist.listener.TablistWorldListener;
import net.serveros.modules.tablist.model.TablistConfig;
import net.serveros.modules.tablist.service.TablistService;
import net.serveros.modules.tablist.service.TablistUpdateScheduler;

import java.util.List;

/**
 * ServerOS Tablist Module coordinating player list names, headers, footers,
 * and client-side ordering.
 */
public class TablistModule extends AbstractModule {

    private TablistService tablistService;
    private TablistUpdateScheduler updateScheduler;
    private TablistPlatformAdapter platformAdapter;

    public TablistModule(ServerOSPlugin plugin) {
        super(plugin, ModuleMetadata.builder("tablist", "Tablist")
                .description("GUI-first customizable player list and tab formatting system")
                .version("1.0.0")
                .dependencies(List.of())
                .optionalDependencies(List.of("ranks", "staff", "player-management"))
                .build());
    }

    @Override
    public void onEnable() {
        RankService rankService = null;
        var optRanks = getPlugin().getModuleManager().getModule("ranks");
        if (optRanks.isPresent() && optRanks.get() instanceof RanksModule ranksModule) {
            rankService = ranksModule.getRankService();
        }

        VanishService vanishService = null;
        var optStaff = getPlugin().getModuleManager().getModule("staff");
        if (optStaff.isPresent() && optStaff.get() instanceof StaffModule staffModule) {
            vanishService = staffModule.getVanishService();
        }

        this.platformAdapter = new PaperTablistAdapter();

        ConfigFile cfg = getModuleConfig();
        TablistConfig config = TablistConfig.loadFrom(cfg);

        this.tablistService = new TablistService(getPlugin(), platformAdapter, rankService, vanishService, config);
        this.updateScheduler = new TablistUpdateScheduler(getPlugin(), tablistService);

        // Register Listeners
        registerListener(new TablistPlayerListener(tablistService));
        registerListener(new TablistWorldListener(tablistService));

        // Register Commands
        getPlugin().getCommandService().registerCommand(new TablistCommand(getPlugin(), tablistService));

        // Start periodic updating and animation tasks
        updateScheduler.start();

        // Perform initial warm-up for all online players
        tablistService.updateAll();

        getLogger().info("TablistModule enabled successfully.");
    }

    @Override
    public void onDisable() {
        if (updateScheduler != null) {
            updateScheduler.stop();
        }
        if (tablistService != null) {
            tablistService.invalidateAll();
        }
        getLogger().info("TablistModule disabled cleanly.");
    }

    @Override
    public void onReload() {
        super.onReload();
        if (tablistService != null) {
            tablistService.setConfig(TablistConfig.loadFrom(getModuleConfig()));
        }
        if (updateScheduler != null) {
            updateScheduler.start();
        }
    }

    public TablistService getTablistService() {
        return tablistService;
    }

    public TablistPlatformAdapter getPlatformAdapter() {
        return platformAdapter;
    }
}
