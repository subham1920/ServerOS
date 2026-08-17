package net.serveros.modules.scoreboard.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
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
import org.mockito.Mockito;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ScoreboardDiffUpdateTest {

    private ServerOSPlugin plugin;
    private ScoreboardPlatformAdapter adapter;
    private ScoreboardLineRenderer renderer;
    private Player player;
    private Objective objective;
    private UUID uuid;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.adapter = Mockito.mock(ScoreboardPlatformAdapter.class);
        this.player = Mockito.mock(Player.class);
        this.objective = Mockito.mock(Objective.class);
        World world = Mockito.mock(World.class);

        when(plugin.getMessageService()).thenReturn(new MessageService(plugin));

        this.uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("DiffPlayer");
        when(player.isOnline()).thenReturn(true);
        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");

        this.renderer = new ScoreboardLineRenderer(plugin, adapter, null, null, null);
    }

    @Test
    @DisplayName("Should skip Bukkit score updates when lines are unchanged (flicker prevention)")
    void testDiffSkipping() {
        List<String> lines = List.of("Static Line 1", "Static Line 2");
        ScoreboardTemplate template = new ScoreboardTemplate("static", "Static", List.of("Title"), lines, true, 20, 10, List.of(), "", 0);
        ScoreboardSession session = new ScoreboardSession(uuid, 1L, null, null, objective, ScoreboardOwnershipState.ACTIVE, "static");

        // First render: force = true
        renderer.renderAndApply(player, session, template, "Title", "20.00", "5.0", 1, "0.00", true);
        verify(adapter, times(1)).setScoreLine(eq(objective), eq(0), eq(15), any());
        verify(adapter, times(1)).setScoreLine(eq(objective), eq(1), eq(14), any());

        // Second render: force = false, content identical
        renderer.renderAndApply(player, session, template, "Title", "20.00", "5.0", 1, "0.00", false);

        // Verification counts should NOT increase because lines were identical
        verify(adapter, times(1)).setScoreLine(eq(objective), eq(0), eq(15), any());
        verify(adapter, times(1)).setScoreLine(eq(objective), eq(1), eq(14), any());
    }
}
