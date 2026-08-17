package net.serveros.modules.utilities;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.message.MessageService;
import net.serveros.modules.utilities.command.DifficultyCommand;
import net.serveros.modules.utilities.command.TimeCommand;
import net.serveros.modules.utilities.command.WeatherCommand;
import net.serveros.modules.utilities.service.DifficultyService;
import net.serveros.modules.utilities.service.TimeService;
import net.serveros.modules.utilities.service.WeatherService;
import org.bukkit.Difficulty;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class UtilityCommandTest {

    private ServerOSPlugin plugin;
    private Server server;
    private World world;
    private Player player;
    private MessageService messageService;

    private TimeService timeService;
    private WeatherService weatherService;
    private DifficultyService difficultyService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        world = mock(World.class);
        player = mock(Player.class);
        messageService = mock(MessageService.class);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getMessageService()).thenReturn(messageService);
        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");
        when(server.getWorlds()).thenReturn(List.of(world));
        when(server.isPrimaryThread()).thenReturn(true);
        when(player.hasPermission(anyString())).thenReturn(true);

        net.serveros.core.permission.PermissionService permService = mock(net.serveros.core.permission.PermissionService.class);
        when(plugin.getPermissionService()).thenReturn(permService);
        when(permService.hasPermission(any(CommandSender.class), anyString())).thenReturn(true);

        timeService = new TimeService(plugin);
        weatherService = new WeatherService(plugin);
        difficultyService = new DifficultyService(plugin);
    }

    @Test
    @DisplayName("Should execute /day command")
    void testDayCommand() {
        TimeCommand cmd = new TimeCommand(plugin, timeService);
        boolean res = cmd.execute(player, "day", new String[]{});
        assertTrue(res);
        verify(world).setTime(1000L);
    }

    @Test
    @DisplayName("Should execute /sun command")
    void testSunCommand() {
        WeatherCommand cmd = new WeatherCommand(plugin, weatherService);
        boolean res = cmd.execute(player, "sun", new String[]{});
        assertTrue(res);
        verify(world).setStorm(false);
    }

    @Test
    @DisplayName("Should execute /difficulty command")
    void testDifficultyCommand() {
        DifficultyCommand cmd = new DifficultyCommand(plugin, difficultyService);
        boolean res = cmd.execute(player, "difficulty", new String[]{"hard"});
        assertTrue(res);
        verify(world).setDifficulty(Difficulty.HARD);
    }
}
