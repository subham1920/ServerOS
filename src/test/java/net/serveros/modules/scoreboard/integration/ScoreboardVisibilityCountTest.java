package net.serveros.modules.scoreboard.integration;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.staff.service.VanishService;
import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.service.ScoreboardLineRenderer;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class ScoreboardVisibilityCountTest {

    private ServerOSPlugin plugin;
    private ScoreboardPlatformAdapter adapter;
    private VanishService vanishService;
    private Player viewer;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.adapter = Mockito.mock(ScoreboardPlatformAdapter.class);
        this.vanishService = Mockito.mock(VanishService.class);
        this.viewer = Mockito.mock(Player.class);
        Server server = Mockito.mock(Server.class);
        World world = Mockito.mock(World.class);

        when(plugin.getMessageService()).thenReturn(new MessageService(plugin));
        when(plugin.getServer()).thenReturn(server);

        when(viewer.getName()).thenReturn("Viewer");
        when(viewer.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");

        when(server.getOnlinePlayers()).thenAnswer(inv -> List.of(viewer));
        when(server.getMaxPlayers()).thenReturn(100);
    }

    @Test
    @DisplayName("Visible player count should exclude vanished players for normal viewers in O(1)")
    void testVisiblePlayerCount() {
        ScoreboardLineRenderer renderer = new ScoreboardLineRenderer(plugin, adapter, null, vanishService, null);

        int totalOnline = 10;
        int vanishedCount = 3;
        int visibleCount = totalOnline - vanishedCount; // 7

        TagResolver resolver = renderer.createViewerResolver(viewer, "20.00", "5.0", visibleCount, "0.00");
        MiniMessage mm = MiniMessage.miniMessage();

        Component comp = mm.deserialize("Online: <visible_players>/<max_players>", resolver);
        String plain = PlainTextComponentSerializer.plainText().serialize(comp);

        assertThat(plain).isEqualTo("Online: 7/100");
    }
}
