package net.serveros.modules.tablist.unit;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.tablist.adapter.TablistPlatformAdapter;
import net.serveros.modules.tablist.service.HeaderFooterRenderer;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TablistPlaceholderTest {

    private ServerOSPlugin plugin;
    private TablistPlatformAdapter adapter;
    private HeaderFooterRenderer renderer;
    private Player player;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.adapter = Mockito.mock(TablistPlatformAdapter.class);
        this.player = Mockito.mock(Player.class);
        Server server = Mockito.mock(Server.class);
        World world = Mockito.mock(World.class);

        MessageService messageService = new MessageService(plugin);
        when(plugin.getMessageService()).thenReturn(messageService);
        when(plugin.getServer()).thenReturn(server);

        when(player.getName()).thenReturn("Subham");
        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("survival");
        when(adapter.getPing(player)).thenReturn(42);

        when(server.getOnlinePlayers()).thenAnswer(inv -> List.of(player));
        when(server.getMaxPlayers()).thenReturn(100);

        this.renderer = new HeaderFooterRenderer(plugin, adapter, null);
    }

    @Test
    @DisplayName("Should evaluate all dynamic placeholders in header lines correctly")
    void testDynamicPlaceholders() {
        List<String> lines = List.of(
                "Player: <player>",
                "Ping: <ping>ms",
                "World: <world>",
                "TPS: <server_tps>",
                "Online: <online_players>/<max_players>"
        );

        Component rendered = renderer.renderLines(player, lines, "19.98");
        String plain = PlainTextComponentSerializer.plainText().serialize(rendered);

        assertThat(plain).contains("Player: Subham");
        assertThat(plain).contains("Ping: 42ms");
        assertThat(plain).contains("World: survival");
        assertThat(plain).contains("TPS: 19.98");
        assertThat(plain).contains("Online: 1/100");
    }
}
