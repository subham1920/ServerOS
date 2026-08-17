package net.serveros.permission;

import net.serveros.core.permission.InternalPermissionProvider;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class PermissionServiceTest {

    @Test
    @DisplayName("Internal permission provider should grant permission to OP senders")
    void testOpHasPermission() {
        InternalPermissionProvider provider = new InternalPermissionProvider();
        CommandSender opSender = Mockito.mock(CommandSender.class);
        when(opSender.isOp()).thenReturn(true);

        assertThat(provider.hasPermission(opSender, "serveros.admin")).isTrue();
        assertThat(provider.hasPermission(opSender, "serveros.custom.perm")).isTrue();
    }

    @Test
    @DisplayName("Internal permission provider should delegate to sender for non-OP")
    void testNonOpPermissionCheck() {
        InternalPermissionProvider provider = new InternalPermissionProvider();
        CommandSender normalSender = Mockito.mock(CommandSender.class);
        when(normalSender.isOp()).thenReturn(false);
        when(normalSender.hasPermission("serveros.use")).thenReturn(true);
        when(normalSender.hasPermission("serveros.admin")).thenReturn(false);

        assertThat(provider.hasPermission(normalSender, "serveros.use")).isTrue();
        assertThat(provider.hasPermission(normalSender, "serveros.admin")).isFalse();
    }

    @Test
    @DisplayName("Internal provider should return op/default primary groups")
    void testPrimaryGroup() {
        InternalPermissionProvider provider = new InternalPermissionProvider();
        Player opPlayer = Mockito.mock(Player.class);
        when(opPlayer.isOp()).thenReturn(true);

        Player regularPlayer = Mockito.mock(Player.class);
        when(regularPlayer.isOp()).thenReturn(false);

        assertThat(provider.getPrimaryGroup(opPlayer)).isEqualTo("op");
        assertThat(provider.getPrimaryGroup(regularPlayer)).isEqualTo("default");
    }
}
