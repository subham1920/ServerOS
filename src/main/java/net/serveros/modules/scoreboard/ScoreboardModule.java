package net.serveros.modules.scoreboard;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.core.config.ConfigFile;
import net.serveros.modules.ranks.RanksModule;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.staff.StaffModule;
import net.serveros.modules.staff.service.StaffModeService;
import net.serveros.modules.staff.service.VanishService;
import net.serveros.modules.scoreboard.adapter.PaperScoreboardAdapter;
import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.command.ScoreboardCommand;
import net.serveros.modules.scoreboard.listener.ScoreboardPlayerListener;
import net.serveros.modules.scoreboard.listener.ScoreboardVitalsListener;
import net.serveros.modules.scoreboard.listener.ScoreboardWorldListener;
import net.serveros.modules.scoreboard.model.ScoreboardConfig;
import net.serveros.modules.scoreboard.service.ScoreboardPreferenceService;
import net.serveros.modules.scoreboard.service.ScoreboardService;
import net.serveros.modules.scoreboard.service.ScoreboardUpdateScheduler;

import java.util.List;

/**
 * ServerOS Scoreboard Module coordinating sidebar scoreboards, animations,
 * dynamic placeholders, and isolated per-player session ownership.
 */
public class ScoreboardModule extends AbstractModule {

    private ScoreboardService scoreboardService;
    private ScoreboardUpdateScheduler updateScheduler;
    private ScoreboardPlatformAdapter platformAdapter;
    private ScoreboardPreferenceService preferenceService;

    public ScoreboardModule(ServerOSPlugin plugin) {
        super(plugin, ModuleMetadata.builder("scoreboard", "Scoreboard")
                .description("GUI-first customizable sidebar scoreboard and animation system")
                .version("1.0.0")
                .dependencies(List.of())
                .optionalDependencies(List.of("ranks", "staff", "tablist", "player-management"))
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
        StaffModeService staffModeService = null;
        var optStaff = getPlugin().getModuleManager().getModule("staff");
        if (optStaff.isPresent() && optStaff.get() instanceof StaffModule staffModule) {
            vanishService = staffModule.getVanishService();
            staffModeService = staffModule.getStaffModeService();
        }

        this.platformAdapter = new PaperScoreboardAdapter();
        this.preferenceService = new ScoreboardPreferenceService(getPlugin().getStorageService());

        ConfigFile cfg = getModuleConfig();
        ScoreboardConfig config = ScoreboardConfig.loadFrom(cfg);

        this.scoreboardService = new ScoreboardService(
                getPlugin(),
                platformAdapter,
                rankService,
                vanishService,
                staffModeService,
                preferenceService,
                config
        );
        this.updateScheduler = new ScoreboardUpdateScheduler(getPlugin(), scoreboardService);

        // Register Listeners
        registerListener(new ScoreboardPlayerListener(scoreboardService));
        registerListener(new ScoreboardWorldListener(scoreboardService));
        registerListener(new ScoreboardVitalsListener(scoreboardService));

        // Register Commands
        getPlugin().getCommandService().registerCommand(new ScoreboardCommand(getPlugin(), scoreboardService));

        // Start periodic schedulers
        updateScheduler.start();

        // Perform initial warm-up for all online players
        scoreboardService.updateAll(true);

        getLogger().info("ScoreboardModule enabled successfully.");
    }

    @Override
    public void onDisable() {
        if (updateScheduler != null) {
            updateScheduler.stop();
        }
        if (scoreboardService != null) {
            boolean restorePrevious = scoreboardService.getConfig().restorePrevious();
            scoreboardService.getSessionManager().releaseAll(restorePrevious);
        }
        if (preferenceService != null) {
            preferenceService.clear();
        }
        getLogger().info("ScoreboardModule disabled cleanly.");
    }

    @Override
    public void onReload() {
        super.onReload();
        if (scoreboardService != null) {
            scoreboardService.setConfig(ScoreboardConfig.loadFrom(getModuleConfig()));
        }
        if (updateScheduler != null) {
            updateScheduler.start();
        }
    }

    public ScoreboardService getScoreboardService() {
        return scoreboardService;
    }

    public ScoreboardPreferenceService getPreferenceService() {
        return preferenceService;
    }

    public ScoreboardPlatformAdapter getPlatformAdapter() {
        return platformAdapter;
    }
}
