package net.serveros.modules.utilities;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.utilities.service.WorldInfoService;
import org.bukkit.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class WorldInfoServiceTest {

    private ServerOSPlugin plugin;
    private World world;
    private WorldBorder border;
    private WorldInfoService worldInfoService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        world = mock(World.class);
        border = mock(WorldBorder.class);

        when(world.getName()).thenReturn("world_nether");
        when(world.getUID()).thenReturn(UUID.randomUUID());
        when(world.getEnvironment()).thenReturn(World.Environment.NETHER);
        when(world.getDifficulty()).thenReturn(Difficulty.HARD);
        when(world.getTime()).thenReturn(18000L);
        when(world.isThundering()).thenReturn(false);
        when(world.hasStorm()).thenReturn(false);
        when(world.getLoadedChunks()).thenReturn(new Chunk[8]);
        when(world.getEntityCount()).thenReturn(25);
        when(world.getSpawnLocation()).thenReturn(new Location(world, 0, 64, 0));
        when(world.getWorldBorder()).thenReturn(border);
        when(border.getSize()).thenReturn(60000000.0);
        when(world.getSeed()).thenReturn(123456789L);

        worldInfoService = new WorldInfoService(plugin);
    }

    @Test
    @DisplayName("Should censor seed if player lacks permission")
    void testCensoredSeed() {
        WorldInfoService.WorldMetadata meta = worldInfoService.getWorldMetadata(world, false);
        assertEquals("Protected", meta.seedString());
    }

    @Test
    @DisplayName("Should reveal seed when player has permission")
    void testRevealedSeed() {
        WorldInfoService.WorldMetadata meta = worldInfoService.getWorldMetadata(world, true);
        assertEquals("123456789", meta.seedString());
    }
}
