package net.serveros.modules.scoreboard.unit;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.model.ScoreboardOwnershipState;
import net.serveros.modules.scoreboard.model.ScoreboardSession;
import net.serveros.modules.scoreboard.model.ScoreboardTemplate;
import net.serveros.modules.scoreboard.service.ScoreboardLineRenderer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Objective;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ScoreboardLineRenderTest {

    private ServerOSPlugin plugin;
    private ScoreboardPlatformAdapter adapter;
    private RankService rankService;
    private ScoreboardLineRenderer renderer;
    private Player player;
    private Objective objective;
    private UUID uuid;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.adapter = Mockito.mock(ScoreboardPlatformAdapter.class);
        this.rankService = Mockito.mock(RankService.class);
        this.player = Mockito.mock(Player.class);
        this.objective = Mockito.mock(Objective.class);
        World world = Mockito.mock(World.class);

        when(plugin.getMessageService()).thenReturn(new MessageService(plugin));

        this.uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("TestUser");
        when(player.isOnline()).thenReturn(true);
        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");

        EffectiveRank rank = new EffectiveRank("Internal", "vip", "VIP", 100, "[VIP] ", "", Map.of(), false, 0);
        when(rankService.getPlayerEffectiveRank(uuid)).thenReturn(CompletableFuture.completedFuture(rank));

        this.renderer = new ScoreboardLineRenderer(plugin, adapter, rankService, null, null);
    }

    @Test
    @DisplayName("Should render multiple identical or empty lines without collision")
    void testIdenticalAndEmptyLines() {
        List<String> lines = List.of(
                "Line 1",
                "",
                "Separator",
                "",
                "Separator"
        );

        ScoreboardTemplate template = new ScoreboardTemplate("test", "Test", List.of("Title"), lines, true, 20, 10, List.of(), "", 0);
        ScoreboardSession session = new ScoreboardSession(uuid, 1L, null, null, objective, ScoreboardOwnershipState.ACTIVE, "test");

        renderer.renderAndApply(player, session, template, "Title", "20.00", "5.0", 1, "100.00", true);

        // Verify setScoreLine was called for all 5 slots
        verify(adapter).setScoreLine(eq(objective), eq(0), eq(15), any());
        verify(adapter).setScoreLine(eq(objective), eq(1), eq(14), any());
        verify(adapter).setScoreLine(eq(objective), eq(2), eq(13), any());
        verify(adapter).setScoreLine(eq(objective), eq(3), eq(12), any());
        verify(adapter).setScoreLine(eq(objective), eq(4), eq(11), any());
    }

    @Test
    @DisplayName("Should reset unused score lines when template shrinks")
    void testShrinkTemplateEviction() {
        ScoreboardSession session = new ScoreboardSession(uuid, 1L, null, null, objective, ScoreboardOwnershipState.ACTIVE, "test");
        session.setLine(5, Component.text("Old Line"));

        List<String> shortLines = List.of("Line 1", "Line 2");
        ScoreboardTemplate shortTemplate = new ScoreboardTemplate("short", "Short", List.of("Title"), shortLines, true, 20, 10, List.of(), "", 0);

        renderer.renderAndApply(player, session, shortTemplate, "Title", "20.00", "5.0", 1, "100.00", true);

        verify(adapter).resetScoreLine(eq(objective), eq(5));
        assertThat(session.getLine(5)).isNull();
    }
}
