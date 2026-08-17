package net.serveros.module;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.api.module.ModuleState;
import net.serveros.api.module.ServerOSModule;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.module.ModuleManager;
import org.bukkit.Server;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class ModuleManagerTest {

    private ServerOSPlugin plugin;
    private ConfigurationService configService;
    private ModuleManager moduleManager;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        configService = Mockito.mock(ConfigurationService.class);
        Server server = Mockito.mock(Server.class);
        PluginManager pm = Mockito.mock(PluginManager.class);

        when(plugin.getServer()).thenReturn(server);
        when(server.getPluginManager()).thenReturn(pm);
        when(plugin.getConfigurationService()).thenReturn(configService);

        moduleManager = new ModuleManager(plugin);
    }

    static class TestModule extends AbstractModule {
        TestModule(ServerOSPlugin plugin, ModuleMetadata metadata) {
            super(plugin, metadata);
        }
    }

    @Test
    @DisplayName("Should resolve dependency order correctly using topological sort")
    void testDependencyTopologicalSort() {
        // Module C depends on B, Module B depends on A
        ModuleMetadata metaA = ModuleMetadata.builder("mod_a", "Module A").build();
        ModuleMetadata metaB = ModuleMetadata.builder("mod_b", "Module B")
                .dependencies(List.of("mod_a"))
                .build();
        ModuleMetadata metaC = ModuleMetadata.builder("mod_c", "Module C")
                .dependencies(List.of("mod_b"))
                .build();

        ServerOSModule modA = new TestModule(plugin, metaA);
        ServerOSModule modB = new TestModule(plugin, metaB);
        ServerOSModule modC = new TestModule(plugin, metaC);

        // Register in reverse order
        moduleManager.registerModule(modC);
        moduleManager.registerModule(modB);
        moduleManager.registerModule(modA);

        moduleManager.loadModules();

        List<ServerOSModule> sorted = moduleManager.getSortedModules();
        assertThat(sorted).hasSize(3);

        int indexA = sorted.indexOf(modA);
        int indexB = sorted.indexOf(modB);
        int indexC = sorted.indexOf(modC);

        assertThat(indexA).isLessThan(indexB);
        assertThat(indexB).isLessThan(indexC);
    }

    @Test
    @DisplayName("Should respect enabled configuration in modules.yml")
    void testEnableModulesWithConfig() {
        ModuleMetadata meta = ModuleMetadata.builder("test_mod", "Test Mod").build();
        ServerOSModule mod = new TestModule(plugin, meta);

        moduleManager.registerModule(mod);
        when(configService.isModuleEnabledInConfig("test_mod")).thenReturn(true);

        moduleManager.loadModules();
        assertThat(mod.getState()).isEqualTo(ModuleState.LOADED);

        moduleManager.enableModules();
        assertThat(mod.getState()).isEqualTo(ModuleState.ENABLED);

        moduleManager.disableModules();
        assertThat(mod.getState()).isEqualTo(ModuleState.DISABLED);
    }

    @Test
    @DisplayName("Should keep disabled module in DISABLED state if configured false")
    void testDisabledModuleState() {
        ModuleMetadata meta = ModuleMetadata.builder("disabled_mod", "Disabled Mod").build();
        ServerOSModule mod = new TestModule(plugin, meta);

        moduleManager.registerModule(mod);
        when(configService.isModuleEnabledInConfig("disabled_mod")).thenReturn(false);

        moduleManager.loadModules();
        moduleManager.enableModules();

        assertThat(mod.getState()).isEqualTo(ModuleState.DISABLED);
    }
}
