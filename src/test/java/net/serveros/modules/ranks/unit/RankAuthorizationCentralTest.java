package net.serveros.modules.ranks.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.ranks.service.RankAuthorizationService;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class RankAuthorizationCentralTest {

    private StaffAuthorityService authorityService;
    private RankAuthorizationService authService;
    private Player modActor;
    private Player adminActor;
    private ConsoleCommandSender console;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        this.authorityService = Mockito.mock(StaffAuthorityService.class);
        this.authService = new RankAuthorizationService(plugin, authorityService);

        this.modActor = Mockito.mock(Player.class);
        this.adminActor = Mockito.mock(Player.class);
        this.console = Mockito.mock(ConsoleCommandSender.class);

        when(authorityService.getAuthority(modActor)).thenReturn(500);
        when(authorityService.getAuthority(adminActor)).thenReturn(800);
    }

    @Test
    @DisplayName("Moderator (500) cannot create or edit Admin rank (800)")
    void testModeratorCannotCreateHigherRank() {
        assertThat(authService.canCreateRank(modActor, 800)).isFalse();
        assertThat(authService.canCreateRank(modActor, 500)).isFalse(); // Equal weight also blocked
        assertThat(authService.canCreateRank(modActor, 300)).isTrue();  // Lower weight allowed
    }

    @Test
    @DisplayName("Admin (800) can assign VIP (100) to regular player (0) but not Moderator (500) assigning Admin (800)")
    void testRankAssignmentAuthorityChecks() {
        UUID targetPlayer = UUID.randomUUID();
        when(authorityService.getAuthority(targetPlayer)).thenReturn(0);

        assertThat(authService.canAssignRank(adminActor, targetPlayer, 500)).isTrue();
        assertThat(authService.canAssignRank(modActor, targetPlayer, 800)).isFalse();

        // Mod assigning to another Mod (500) is blocked
        UUID modTarget = UUID.randomUUID();
        when(authorityService.getAuthority(modTarget)).thenReturn(500);
        assertThat(authService.canAssignRank(modActor, modTarget, 100)).isFalse();
    }

    @Test
    @DisplayName("Console always has absolute MAX authority")
    void testConsoleAuthority() {
        UUID ownerTarget = UUID.randomUUID();
        when(authorityService.getAuthority(ownerTarget)).thenReturn(1000);

        assertThat(authService.canCreateRank(console, 1000)).isTrue();
        assertThat(authService.canAssignRank(console, ownerTarget, 1000)).isTrue();
        assertThat(authService.canDeleteRank(console, 1000)).isTrue();
    }
}
