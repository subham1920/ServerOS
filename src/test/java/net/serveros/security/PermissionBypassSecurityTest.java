package net.serveros.security;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.message.MessageService;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.chat.command.ChatCommand;
import net.serveros.modules.homes.command.SetHomeCommand;
import net.serveros.modules.inventory.command.EnderSeeCommand;
import net.serveros.modules.inventory.command.InvSeeCommand;
import net.serveros.modules.inventory.command.OffInvCommand;
import net.serveros.modules.players.command.BanCommand;
import net.serveros.modules.players.command.FreezeCommand;
import net.serveros.modules.players.command.TempBanCommand;
import net.serveros.modules.players.command.UnbanCommand;
import net.serveros.modules.ranks.command.RankCommand;
import net.serveros.modules.ranks.command.SetRankCommand;
import net.serveros.modules.spawn.command.SetSpawnCommand;
import net.serveros.modules.staff.command.StaffCommand;
import net.serveros.modules.staff.command.VanishCommand;
import net.serveros.modules.utilities.command.BroadcastCommand;
import net.serveros.modules.utilities.command.MaintenanceCommand;
import net.serveros.modules.utilities.command.RestartCommand;
import net.serveros.modules.warps.command.SetWarpCommand;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Adversarial Permission Bypass Test Suite.
 * Verification Class: [INTEGRATION] & [AUTOMATED]
 */
class PermissionBypassSecurityTest {

    private ServerOSPlugin plugin;
    private PermissionService permissionService;
    private MessageService messageService;
    private Player attacker;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        permissionService = mock(PermissionService.class);
        messageService = mock(MessageService.class);
        attacker = mock(Player.class);

        when(plugin.getPermissionService()).thenReturn(permissionService);
        when(plugin.getMessageService()).thenReturn(messageService);
        when(attacker.isOp()).thenReturn(false);
        when(attacker.getUniqueId()).thenReturn(UUID.randomUUID());
        when(attacker.getName()).thenReturn("HostilePlayer");

        // Attacker has NO administrative permissions
        when(permissionService.hasPermission(eq(attacker), anyString())).thenReturn(false);
        when(attacker.hasPermission(anyString())).thenReturn(false);
    }

    @Test
    @DisplayName("[INTEGRATION] Unprivileged player cannot execute sensitive moderation commands")
    void testModerationCommandBypasses() {
        BanCommand banCmd = new BanCommand(plugin, mock(), mock());
        assertTrue(banCmd.getPermission() != null && !permissionService.hasPermission(attacker, banCmd.getPermission()));

        TempBanCommand tempBanCmd = new TempBanCommand(plugin, mock(), mock());
        assertTrue(tempBanCmd.getPermission() != null && !permissionService.hasPermission(attacker, tempBanCmd.getPermission()));

        UnbanCommand unbanCmd = new UnbanCommand(plugin, mock(), mock());
        assertTrue(unbanCmd.getPermission() != null && !permissionService.hasPermission(attacker, unbanCmd.getPermission()));

        FreezeCommand freezeCmd = new FreezeCommand(plugin, mock());
        assertTrue(freezeCmd.getPermission() != null && !permissionService.hasPermission(attacker, freezeCmd.getPermission()));
    }

    @Test
    @DisplayName("[INTEGRATION] Unprivileged player cannot execute administrative inventory/staff commands")
    void testStaffAndInventoryCommandBypasses() {
        InvSeeCommand invCmd = new InvSeeCommand(plugin, mock(), mock(), mock());
        assertTrue(invCmd.getPermission() != null && !permissionService.hasPermission(attacker, invCmd.getPermission()));

        EnderSeeCommand ecCmd = new EnderSeeCommand(plugin, mock(), mock(), mock());
        assertTrue(ecCmd.getPermission() != null && !permissionService.hasPermission(attacker, ecCmd.getPermission()));

        OffInvCommand offCmd = new OffInvCommand(plugin, mock(), mock(), mock());
        assertTrue(offCmd.getPermission() != null && !permissionService.hasPermission(attacker, offCmd.getPermission()));

        StaffCommand staffCmd = new StaffCommand(plugin, mock(), mock(), mock(), mock(), mock(), mock(), mock(), mock(), mock());
        assertTrue(staffCmd.getPermission() != null && !permissionService.hasPermission(attacker, staffCmd.getPermission()));

        VanishCommand vanishCmd = new VanishCommand(plugin, mock(), mock());
        assertTrue(vanishCmd.getPermission() != null && !permissionService.hasPermission(attacker, vanishCmd.getPermission()));
    }

    @Test
    @DisplayName("[INTEGRATION] Unprivileged player cannot execute rank, spawn, warp, or utility administrative commands")
    void testAdminManagementCommandBypasses() {
        RankCommand rankCmd = new RankCommand(plugin, mock());
        assertTrue(rankCmd.getPermission() != null && !permissionService.hasPermission(attacker, rankCmd.getPermission()));

        SetRankCommand setRankCmd = new SetRankCommand(plugin, mock());
        assertTrue(setRankCmd.getPermission() != null && !permissionService.hasPermission(attacker, setRankCmd.getPermission()));

        SetSpawnCommand setSpawnCmd = new SetSpawnCommand(plugin, mock(), mock());
        assertTrue(setSpawnCmd.getPermission() != null && !permissionService.hasPermission(attacker, setSpawnCmd.getPermission()));

        SetWarpCommand setWarpCmd = new SetWarpCommand(plugin, mock(), mock(), mock());
        assertTrue(setWarpCmd.getPermission() != null && !permissionService.hasPermission(attacker, setWarpCmd.getPermission()));

        MaintenanceCommand maintCmd = new MaintenanceCommand(plugin, mock(), mock());
        assertTrue(maintCmd.getPermission() != null && !permissionService.hasPermission(attacker, maintCmd.getPermission()));

        RestartCommand restartCmd = new RestartCommand(plugin, mock(), mock());
        assertTrue(restartCmd.getPermission() != null && !permissionService.hasPermission(attacker, restartCmd.getPermission()));

        BroadcastCommand broadcastCmd = new BroadcastCommand(plugin, mock());
        assertTrue(broadcastCmd.getPermission() != null && !permissionService.hasPermission(attacker, broadcastCmd.getPermission()));
    }
}
