package net.serveros.modules.utilities;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.utilities.service.DifficultyService;
import org.bukkit.Difficulty;
import org.bukkit.Server;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.*;

class DifficultyServiceTest {

    private ServerOSPlugin plugin;
    private Server server;
    private World world;
    private DifficultyService difficultyService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        world = mock(World.class);

        when(plugin.getServer()).thenReturn(server);
        when(server.isPrimaryThread()).thenReturn(true);

        difficultyService = new DifficultyService(plugin);
    }

    @Test
    @DisplayName("Should parse difficulty strings")
    void testParseDifficulty() {
        assertEquals(Difficulty.PEACEFUL, difficultyService.parseDifficulty("peaceful"));
        assertEquals(Difficulty.EASY, difficultyService.parseDifficulty("easy"));
        assertEquals(Difficulty.NORMAL, difficultyService.parseDifficulty("normal"));
        assertEquals(Difficulty.HARD, difficultyService.parseDifficulty("hard"));
        assertNull(difficultyService.parseDifficulty("impossible"));
    }

    @Test
    @DisplayName("Should set world difficulty")
    void testSetDifficulty() {
        difficultyService.setDifficulty(world, Difficulty.HARD);
        verify(world).setDifficulty(Difficulty.HARD);
    }
}
