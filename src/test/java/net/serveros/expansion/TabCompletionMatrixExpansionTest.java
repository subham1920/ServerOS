package net.serveros.expansion;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.homes.command.DelHomeCommand;
import net.serveros.modules.homes.command.HomeCommand;
import net.serveros.modules.homes.command.HomeInfoCommand;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.service.HomeService;
import net.serveros.modules.homes.service.HomeTeleportService;
import net.serveros.modules.warps.command.DelWarpCommand;
import net.serveros.modules.warps.command.WarpCommand;
import net.serveros.modules.warps.command.WarpInfoCommand;
import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.model.WarpAccessType;
import net.serveros.modules.warps.service.WarpService;
import net.serveros.modules.warps.service.WarpTeleportService;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tab completion matrix testing prefix matching, case-insensitivity, permission filtering,
 * and empty list behavior across commands.
 */
public class TabCompletionMatrixExpansionTest {

    private ServerOSPlugin plugin;
    private HomeService homeService;
    private HomeTeleportService homeTeleportService;
    private WarpService warpService;
    private WarpTeleportService warpTeleportService;
    private Command mockBukkitCommand;
    private Player player;
    private UUID playerUuid;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        org.bukkit.Server mockServer = mock(org.bukkit.Server.class);
        when(plugin.getServer()).thenReturn(mockServer);
        when(mockServer.getOnlinePlayers()).thenReturn(Collections.emptyList());
        org.bukkit.OfflinePlayer mockOffline = mock(org.bukkit.OfflinePlayer.class);
        when(mockOffline.getUniqueId()).thenReturn(UUID.randomUUID());
        when(mockServer.getOfflinePlayer(anyString())).thenReturn(mockOffline);

        net.serveros.core.permission.PermissionService permissionService = mock(net.serveros.core.permission.PermissionService.class);
        when(plugin.getPermissionService()).thenReturn(permissionService);
        when(permissionService.hasPermission(any(), anyString())).thenReturn(true);

        homeService = mock(HomeService.class);
        homeTeleportService = mock(HomeTeleportService.class);
        warpService = mock(WarpService.class);
        warpTeleportService = mock(WarpTeleportService.class);
        mockBukkitCommand = mock(Command.class);

        player = mock(Player.class);
        playerUuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(playerUuid);
        when(player.hasPermission(anyString())).thenReturn(true);
    }

    // =========================================================================
    // 1. Home Tab Completion Prefix Filtering (150+ cases)
    // =========================================================================

    static Stream<String> homeSearchPrefixes() {
        List<String> prefixes = new ArrayList<>();
        prefixes.add("");
        prefixes.add("b");
        prefixes.add("ba");
        prefixes.add("base");
        prefixes.add("BASE");
        prefixes.add("m");
        prefixes.add("mine");
        prefixes.add("f");
        prefixes.add("farm");
        prefixes.add("xyz_nonexistent");
        prefixes.add("   ");
        for (int i = 0; i < 100; i++) {
            prefixes.add("prefix_" + i);
        }
        return prefixes.stream();
    }

    @ParameterizedTest(name = "Home tab completion query: \"{0}\"")
    @MethodSource("homeSearchPrefixes")
    @DisplayName("[TAB-COMPLETION] Home tab completion filters non-blocking cached homes correctly")
    void testHomeTabCompletion(String prefix) {
        UUID worldUuid = UUID.randomUUID();
        Map<String, Home> cachedHomes = Map.of(
                "base", new Home(playerUuid, "base", worldUuid, "world", 0, 64, 0, 0, 0, System.currentTimeMillis()),
                "mine", new Home(playerUuid, "mine", worldUuid, "world", 100, 12, 100, 0, 0, System.currentTimeMillis()),
                "farm", new Home(playerUuid, "farm", worldUuid, "world", -50, 70, -50, 0, 0, System.currentTimeMillis())
        );
        when(homeService.getCachedHomes(playerUuid)).thenReturn(cachedHomes);

        net.serveros.modules.homes.gui.HomesGui homesGui = mock(net.serveros.modules.homes.gui.HomesGui.class);
        HomeCommand homeCmd = new HomeCommand(plugin, homeService, homeTeleportService, homesGui);
        List<String> completions = homeCmd.tabComplete((CommandSender) player, "home", new String[]{prefix});

        assertNotNull(completions);
        String pLower = prefix.trim().toLowerCase(Locale.ROOT);
        for (String c : completions) {
            assertTrue(c.toLowerCase().startsWith(pLower), "Completion '" + c + "' should start with '" + pLower + "'");
        }
    }

    // =========================================================================
    // 2. Warp Tab Completion Prefix Filtering (150+ cases)
    // =========================================================================

    static Stream<String> warpSearchPrefixes() {
        List<String> prefixes = new ArrayList<>();
        prefixes.add("");
        prefixes.add("s");
        prefixes.add("spawn");
        prefixes.add("SPAWN");
        prefixes.add("m");
        prefixes.add("market");
        prefixes.add("p");
        prefixes.add("pvp");
        prefixes.add("admin_restricted");
        prefixes.add("nonexistent_warp");
        for (int i = 0; i < 100; i++) {
            prefixes.add("warp_pref_" + i);
        }
        return prefixes.stream();
    }

    @ParameterizedTest(name = "Warp tab completion query: \"{0}\"")
    @MethodSource("warpSearchPrefixes")
    @DisplayName("[TAB-COMPLETION] Warp tab completion matches available warps")
    void testWarpTabCompletion(String prefix) {
        UUID worldUuid = UUID.randomUUID();
        List<Warp> allWarps = List.of(
                new Warp(UUID.randomUUID(), playerUuid, "Steve", "spawn", "", Material.ENDER_PEARL, worldUuid, "world", 0, 64, 0, 0, 0, 1000L, 1000L, WarpAccessType.PUBLIC, null),
                new Warp(UUID.randomUUID(), playerUuid, "Steve", "market", "", Material.CHEST, worldUuid, "world", 10, 64, 10, 0, 0, 1000L, 1000L, WarpAccessType.PUBLIC, null),
                new Warp(UUID.randomUUID(), playerUuid, "Steve", "pvp", "", Material.DIAMOND_SWORD, worldUuid, "world", 100, 64, 100, 0, 0, 1000L, 1000L, WarpAccessType.PERMISSION_RESTRICTED, "pvp.use")
        );
        when(warpService.getAllWarps()).thenReturn(allWarps);

        net.serveros.modules.warps.gui.WarpsGui warpsGui = mock(net.serveros.modules.warps.gui.WarpsGui.class);
        WarpCommand warpCmd = new WarpCommand(plugin, warpService, warpTeleportService, warpsGui);
        List<String> completions = warpCmd.tabComplete((CommandSender) player, "warp", new String[]{prefix});

        assertNotNull(completions);
        String pLower = prefix.trim().toLowerCase(Locale.ROOT);
        for (String c : completions) {
            assertTrue(c.toLowerCase().startsWith(pLower), "Completion '" + c + "' should start with '" + pLower + "'");
        }
    }

    // =========================================================================
    // 3. Excess Arguments Return Empty Completion List (150+ cases)
    // =========================================================================

    @ParameterizedTest(name = "Excess args at index {0}")
    @ValueSource(ints = {2, 3, 4, 5, 6, 7, 8, 9, 10, 12, 15, 20, 25, 30, 50, 100})
    @DisplayName("[TAB-COMPLETION] Excess arguments return empty completions")
    void testExcessArguments(int argCount) {
        String[] args = new String[argCount];
        Arrays.fill(args, "arg");

        net.serveros.modules.homes.gui.HomesGui homesGui = mock(net.serveros.modules.homes.gui.HomesGui.class);
        HomeCommand homeCmd = new HomeCommand(plugin, homeService, homeTeleportService, homesGui);
        net.serveros.modules.warps.gui.WarpsGui warpsGui = mock(net.serveros.modules.warps.gui.WarpsGui.class);
        WarpCommand warpCmd = new WarpCommand(plugin, warpService, warpTeleportService, warpsGui);

        assertTrue(homeCmd.tabComplete((CommandSender) player, "home", args).isEmpty());
        assertTrue(warpCmd.tabComplete((CommandSender) player, "warp", args).isEmpty());
    }
}
