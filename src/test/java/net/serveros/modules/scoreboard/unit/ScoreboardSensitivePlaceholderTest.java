package net.serveros.modules.scoreboard.unit;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.staff.service.StaffModeService;
import net.serveros.modules.staff.service.VanishService;
import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.service.ScoreboardLineRenderer;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class ScoreboardSensitivePlaceholderTest {

    private ServerOSPlugin plugin;
    private ScoreboardPlatformAdapter adapter;
    private VanishService vanishService;
    private StaffModeService staffModeService;
    private Player normalPlayer;
    private Player staffPlayer;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.adapter = Mockito.mock(ScoreboardPlatformAdapter.class);
        this.vanishService = Mockito.mock(VanishService.class);
        this.staffModeService = Mockito.mock(StaffModeService.class);
        this.normalPlayer = Mockito.mock(Player.class);
        this.staffPlayer = Mockito.mock(Player.class);
        Server server = Mockito.mock(Server.class);
        World world = Mockito.mock(World.class);

        when(plugin.getMessageService()).thenReturn(new MessageService(plugin));
        when(plugin.getServer()).thenReturn(server);

        UUID staffUuid = UUID.randomUUID();
        when(staffPlayer.getUniqueId()).thenReturn(staffUuid);
        when(staffPlayer.getName()).thenReturn("ModStaff");
        when(staffPlayer.getWorld()).thenReturn(world);
        when(staffPlayer.hasPermission("serveros.staff.mode")).thenReturn(true);
        when(staffModeService.isInStaffMode(staffUuid)).thenReturn(true);
        when(vanishService.isVanished(staffPlayer)).thenReturn(true);
        when(vanishService.canSeeVanished(staffPlayer, 1000)).thenReturn(true);

        UUID normalUuid = UUID.randomUUID();
        when(normalPlayer.getUniqueId()).thenReturn(normalUuid);
        when(normalPlayer.getName()).thenReturn("NormalUser");
        when(normalPlayer.getWorld()).thenReturn(world);
        when(normalPlayer.hasPermission("serveros.staff.mode")).thenReturn(false);
        when(vanishService.isVanished(normalPlayer)).thenReturn(false);
        when(vanishService.canSeeVanished(normalPlayer, 1000)).thenReturn(false);

        when(server.getOnlinePlayers()).thenAnswer(inv -> List.of(normalPlayer, staffPlayer));
        when(server.getMaxPlayers()).thenReturn(50);
    }

    @Test
    @DisplayName("Staff badges and vanish indicators should only be visible on authorized staff")
    void testSensitiveBadges() {
        ScoreboardLineRenderer renderer = new ScoreboardLineRenderer(plugin, adapter, null, vanishService, staffModeService);

        TagResolver staffResolver = renderer.createViewerResolver(staffPlayer, "20.00", "5.0", 2, "0.00");
        TagResolver normalResolver = renderer.createViewerResolver(normalPlayer, "20.00", "5.0", 1, "0.00");

        MiniMessage mm = MiniMessage.miniMessage();
        String tpl = "Staff: <staff> | Vanish: <vanished>";

        Component staffComp = mm.deserialize(tpl, staffResolver);
        String staffPlain = PlainTextComponentSerializer.plainText().serialize(staffComp);
        assertThat(staffPlain).contains("[STAFF]");
        assertThat(staffPlain).contains("[V]");

        Component normalComp = mm.deserialize(tpl, normalResolver);
        String normalPlain = PlainTextComponentSerializer.plainText().serialize(normalComp);
        assertThat(normalPlain).doesNotContain("[STAFF]");
        assertThat(normalPlain).doesNotContain("[V]");
    }
}
