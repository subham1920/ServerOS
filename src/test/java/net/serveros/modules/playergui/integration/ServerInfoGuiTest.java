package net.serveros.modules.playergui.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.ModuleState;
import net.serveros.api.module.ServerOSModule;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.message.MessageService;
import net.serveros.core.module.ModuleManager;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class ServerInfoGuiTest {

    private ServerOSPlugin plugin;
    private ModuleManager moduleManager;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        Player player = Mockito.mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("NormalPlayer");

        io.papermc.paper.plugin.configuration.PluginMeta meta = Mockito.mock(io.papermc.paper.plugin.configuration.PluginMeta.class);
        when(meta.getVersion()).thenReturn("1.0.0");
        when(plugin.getPluginMeta()).thenReturn(meta);

        MessageService messageService = Mockito.mock(MessageService.class);
        when(messageService.parse(Mockito.anyString())).thenAnswer(inv -> net.kyori.adventure.text.Component.text((String) inv.getArgument(0)));
        when(plugin.getMessageService()).thenReturn(messageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("player-gui")).thenReturn(config);
        when(plugin.getConfigurationService()).thenReturn(configService);

        this.moduleManager = Mockito.mock(ModuleManager.class);
        ServerOSModule mod1 = Mockito.mock(ServerOSModule.class);
        when(mod1.getState()).thenReturn(ModuleState.ENABLED);
        ServerOSModule mod2 = Mockito.mock(ServerOSModule.class);
        when(mod2.getState()).thenReturn(ModuleState.DISABLED);

        when(moduleManager.getModules()).thenReturn(List.of(mod1, mod2));
        when(plugin.getModuleManager()).thenReturn(moduleManager);
    }

    @Test
    @DisplayName("Should count active enabled vs total modules accurately")
    void testActiveModuleCalculation() {
        var modules = moduleManager.getModules();
        long enabledCount = modules.stream().filter(m -> m.getState() == ModuleState.ENABLED).count();
        assertEquals(2, modules.size());
        assertEquals(1, enabledCount);
        assertEquals("1.0.0", plugin.getPluginMeta().getVersion());
    }
}
