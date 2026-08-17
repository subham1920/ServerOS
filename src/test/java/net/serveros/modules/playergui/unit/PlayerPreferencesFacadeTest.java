package net.serveros.modules.playergui.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.playergui.service.PlayerPreferencesFacadeService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class PlayerPreferencesFacadeTest {

    private ServerOSPlugin plugin;
    private ModuleManager moduleManager;
    private PlayerPreferencesFacadeService facade;
    private Player player;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.moduleManager = Mockito.mock(ModuleManager.class);
        when(plugin.getModuleManager()).thenReturn(moduleManager);

        this.facade = new PlayerPreferencesFacadeService(plugin);
        this.player = Mockito.mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
    }

    @Test
    @DisplayName("Should return safe defaults when modules are disabled or absent")
    void testSafeDefaultsWhenModulesAbsent() {
        when(moduleManager.getModule("scoreboard")).thenReturn(Optional.empty());
        when(moduleManager.getModule("tpa")).thenReturn(Optional.empty());
        when(moduleManager.getModule("chat")).thenReturn(Optional.empty());

        assertFalse(facade.isScoreboardAvailable());
        assertTrue(facade.isScoreboardEnabled(player)); // Default true fallback

        assertFalse(facade.isTpaAvailable());
        assertTrue(facade.isTpaEnabled(player)); // Default true fallback

        assertFalse(facade.isChatAvailable());
        assertTrue(facade.isMentionsSoundEnabled(player)); // Default true fallback
    }
}
