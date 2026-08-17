package net.serveros.modules.scoreboard.unit;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.service.ScoreboardLineRenderer;
import org.bukkit.Location;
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

class ScoreboardPlaceholderTest {

    private ServerOSPlugin plugin;
    private ScoreboardPlatformAdapter adapter;
    private ScoreboardLineRenderer renderer;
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

        when(player.getName()).thenReturn("TestHero");
        when(player.getPing()).thenReturn(45);
        when(player.getHealth()).thenReturn(18.5);
        when(player.getFoodLevel()).thenReturn(20);
        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("survival");

        Location loc = new Location(world, 100, 64, -250);
        when(player.getLocation()).thenReturn(loc);

        when(server.getOnlinePlayers()).thenAnswer(inv -> List.of(player));
        when(server.getMaxPlayers()).thenReturn(200);

        this.renderer = new ScoreboardLineRenderer(plugin, adapter, null, null, null);
    }

    @Test
    @DisplayName("Should resolve all dynamic placeholders correctly")
    void testDynamicPlaceholders() {
        TagResolver resolver = renderer.createViewerResolver(player, "19.95", "12.3", 1, "500.25");
        MiniMessage mm = MiniMessage.miniMessage();

        String raw = "Player: <player> | Ping: <ping>ms | Health: <health> | World: <world> | Coords: <x>,<y>,<z> | Bal: <balance> | TPS: <server_tps>";
        Component comp = mm.deserialize(raw, resolver);
        String plain = PlainTextComponentSerializer.plainText().serialize(comp);

        assertThat(plain).contains("Player: TestHero");
        assertThat(plain).contains("Ping: 45ms");
        assertThat(plain).contains("Health: 18.5");
        assertThat(plain).contains("World: survival");
        assertThat(plain).contains("Coords: 100,64,-250");
        assertThat(plain).contains("Bal: 500.25");
        assertThat(plain).contains("TPS: 19.95");
    }
}
