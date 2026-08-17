package net.serveros.modules.utilities;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.utilities.model.TypedGameRule;
import net.serveros.modules.utilities.service.GameRuleService;
import org.bukkit.Server;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GameRuleServiceTest {

    private ServerOSPlugin plugin;
    private Server server;
    private World world;
    private GameRuleService gameRuleService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        world = mock(World.class);

        when(plugin.getServer()).thenReturn(server);
        when(server.isPrimaryThread()).thenReturn(true);

        gameRuleService = new GameRuleService(plugin);
    }

    @Test
    @DisplayName("Should populate and manage registered typed GameRules")
    void testCatalogPopulated() {
        TypedGameRule<Boolean> rule = new TypedGameRule<>(null, "keepInventory", Boolean.class, "Player Mechanics", "Keep Inventory On Death");
        gameRuleService.registerRule(rule);

        assertFalse(gameRuleService.getAllRules().isEmpty());
        assertTrue(gameRuleService.getRule("keepInventory").isPresent());
    }

    @Test
    @DisplayName("Should find boolean GameRules like doDaylightCycle or keepInventory")
    void testFindBooleanRule() {
        TypedGameRule<Boolean> rule = new TypedGameRule<>(null, "doDaylightCycle", Boolean.class, "World & Environment", "Daylight Cycle");
        gameRuleService.registerRule(rule);

        Optional<TypedGameRule<?>> opt = gameRuleService.getRule("doDaylightCycle");
        assertTrue(opt.isPresent());
        assertTrue(opt.get().isBoolean());
        assertEquals(Boolean.class, opt.get().type());
        assertFalse(opt.get().isInteger());
    }

    @Test
    @DisplayName("Should toggle boolean GameRule")
    void testToggleBooleanRule() {
        TypedGameRule<Boolean> rule = new TypedGameRule<>(null, "doDaylightCycle", Boolean.class, "World & Environment", "Daylight Cycle");
        gameRuleService.registerRule(rule);

        boolean toggled = gameRuleService.toggleBooleanRule(world, rule);
        assertTrue(toggled);
    }
}
