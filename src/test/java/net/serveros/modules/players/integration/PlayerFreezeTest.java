package net.serveros.modules.players.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import net.serveros.modules.players.listener.PlayerFreezeListener;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class PlayerFreezeTest {

    private ServerOSPlugin plugin;
    private PlayerFreezeService freezeService;
    private PlayerFreezeListener freezeListener;
    private Player player;
    private World world;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        freezeService = Mockito.mock(PlayerFreezeService.class);
        freezeListener = new PlayerFreezeListener(plugin, freezeService);
        player = Mockito.mock(Player.class);
        world = Mockito.mock(World.class);
    }

    @Test
    @DisplayName("Should cancel positional translation while preserving look angles for frozen player")
    void shouldCancelMovementWhileAllowingRotation() {
        when(freezeService.isFrozen(player)).thenReturn(true);

        Location from = new Location(world, 100.0, 64.0, 100.0, 0.0f, 0.0f);
        Location to = new Location(world, 105.0, 64.0, 105.0, 45.0f, 30.0f); // Moved 5 blocks & rotated head

        PlayerMoveEvent event = new PlayerMoveEvent(player, from, to);
        freezeListener.onPlayerMove(event);

        Location finalTo = event.getTo();
        assertEquals(100.0, finalTo.getX());
        assertEquals(64.0, finalTo.getY());
        assertEquals(100.0, finalTo.getZ());
        assertEquals(45.0f, finalTo.getYaw());
        assertEquals(30.0f, finalTo.getPitch());
    }
}
