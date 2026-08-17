package net.serveros.modules.spawn.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.spawn.gui.SpawnConfirmResetGui;
import net.serveros.modules.spawn.gui.SpawnInfoGui;
import net.serveros.modules.spawn.gui.SpawnSettingsGui;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnProtectionService;
import net.serveros.modules.spawn.service.SpawnService;
import net.serveros.modules.spawn.service.SpawnTeleportService;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpawnGuiSecurityTest {

    private ServerOSPlugin plugin;
    private Player player;
    private SpawnSettingsGui settingsGui;
    private SpawnInfoGui infoGui;
    private SpawnConfirmResetGui confirmResetGui;
    private SpawnAuthorizationService authService;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        Server server = Mockito.mock(Server.class);
        World world = Mockito.mock(World.class);
        this.player = Mockito.mock(Player.class);
        UUID worldUuid = UUID.randomUUID();

        when(plugin.getServer()).thenReturn(server);
        when(world.getUID()).thenReturn(worldUuid);
        when(world.getName()).thenReturn("world");
        when(world.getSpawnLocation()).thenReturn(new Location(world, 0, 64, 0));
        when(server.getWorld(worldUuid)).thenReturn(world);
        when(server.getWorld("world")).thenReturn(world);

        // Bukkit.createInventory mock
        when(server.createInventory(Mockito.any(), Mockito.anyInt(), Mockito.any(net.kyori.adventure.text.Component.class)))
                .thenAnswer(inv -> Mockito.mock(Inventory.class));

        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("AdminPlayer");
        when(player.getWorld()).thenReturn(world);
        when(player.isOnline()).thenReturn(true);

        StorageService storageService = Mockito.mock(StorageService.class);
        when(storageService.saveData(Mockito.anyString(), Mockito.anyString(), Mockito.anyMap()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(plugin.getStorageService()).thenReturn(storageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("spawn")).thenReturn(config);
        when(config.getString("spawn.world-selection.mode", "GLOBAL_FIRST")).thenReturn("GLOBAL_FIRST");
        when(plugin.getConfigurationService()).thenReturn(configService);

        this.authService = Mockito.mock(SpawnAuthorizationService.class);
        SpawnService spawnService = new SpawnService(plugin, authService);
        SpawnTeleportService teleportService = new SpawnTeleportService(plugin, authService);
        SpawnProtectionService protectionService = new SpawnProtectionService(plugin, spawnService, authService);

        this.confirmResetGui = new SpawnConfirmResetGui(plugin, spawnService);
        this.settingsGui = new SpawnSettingsGui(plugin, spawnService, teleportService, protectionService, authService);
        this.infoGui = new SpawnInfoGui(plugin, spawnService, teleportService);
        this.settingsGui.init(confirmResetGui);
    }

    @Test
    @DisplayName("Should block unauthorized players from opening admin GUI")
    void testUnauthorizedAdminGuiBlocked() {
        when(authService.canAdmin(player)).thenReturn(false);
        net.serveros.core.message.MessageService msgService = Mockito.mock(net.serveros.core.message.MessageService.class);
        when(plugin.getMessageService()).thenReturn(msgService);

        settingsGui.open(player);

        verify(player, never()).openInventory(Mockito.any(Inventory.class));
        verify(msgService).send(player, "general.no-permission");
    }
}
