package net.serveros.modules.playergui.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.ModuleState;
import net.serveros.api.module.ServerOSModule;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class PlayerHubModuleDetectionTest {

    private ServerOSPlugin plugin;
    private ModuleManager moduleManager;
    private PlayerHubIntegrationService integrationService;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.moduleManager = Mockito.mock(ModuleManager.class);
        when(plugin.getModuleManager()).thenReturn(moduleManager);
        this.integrationService = new PlayerHubIntegrationService(plugin);
    }

    @Test
    @DisplayName("Should detect enabled vs disabled modules accurately")
    void testModuleDetection() {
        ServerOSModule enabledMod = Mockito.mock(ServerOSModule.class);
        when(enabledMod.getState()).thenReturn(ModuleState.ENABLED);
        when(moduleManager.getModule("homes")).thenReturn(Optional.of(enabledMod));

        ServerOSModule disabledMod = Mockito.mock(ServerOSModule.class);
        when(disabledMod.getState()).thenReturn(ModuleState.DISABLED);
        when(moduleManager.getModule("warps")).thenReturn(Optional.of(disabledMod));

        when(moduleManager.getModule("spawn")).thenReturn(Optional.empty());

        assertTrue(integrationService.isModuleEnabled("homes"));
        assertFalse(integrationService.isModuleEnabled("warps"));
        assertFalse(integrationService.isModuleEnabled("spawn"));
    }
}
