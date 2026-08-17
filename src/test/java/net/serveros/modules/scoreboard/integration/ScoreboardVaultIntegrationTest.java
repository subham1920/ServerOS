package net.serveros.modules.scoreboard.integration;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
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

class ScoreboardVaultIntegrationTest {

    private ServerOSPlugin plugin;
    private ScoreboardPlatformAdapter adapter;
    private Player player;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.adapter = Mockito.mock(ScoreboardPlatformAdapter.class);
        this.player = Mockito.mock(Player.class);
        Server server = Mockito.mock(Server.class);
        World world = Mockito.mock(World.class);

        when(plugin.getMessageService()).thenReturn(new MessageService(plugin));
        when(plugin.getServer()).thenReturn(server);

        when(player.getName()).thenReturn("VaultUser");
        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");

        when(server.getOnlinePlayers()).thenAnswer(inv -> List.of(player));
        when(server.getMaxPlayers()).thenReturn(50);
    }

    @Test
    @DisplayName("Should format balance when available and render fallback when absent")
    void testBalanceFormatting() {
        ScoreboardLineRenderer renderer = new ScoreboardLineRenderer(plugin, adapter, null, null, null);

        TagResolver resolverPresent = renderer.createViewerResolver(player, "20.00", "5.0", 1, "1250.50");
        Component comp1 = MiniMessage.miniMessage().deserialize("Balance: $<balance>", resolverPresent);
        String plain1 = PlainTextComponentSerializer.plainText().serialize(comp1);
        assertThat(plain1).isEqualTo("Balance: $1250.50");

        TagResolver resolverAbsent = renderer.createViewerResolver(player, "20.00", "5.0", 1, "N/A");
        Component comp2 = MiniMessage.miniMessage().deserialize("Balance: $<balance>", resolverAbsent);
        String plain2 = PlainTextComponentSerializer.plainText().serialize(comp2);
        assertThat(plain2).isEqualTo("Balance: $N/A");
    }
}
