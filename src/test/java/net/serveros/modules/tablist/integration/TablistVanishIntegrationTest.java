package net.serveros.modules.tablist.integration;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.staff.service.VanishService;
import net.serveros.modules.tablist.adapter.TablistPlatformAdapter;
import net.serveros.modules.tablist.model.TablistConfig;
import net.serveros.modules.tablist.service.HeaderFooterRenderer;
import net.serveros.modules.tablist.service.PlayerListRenderer;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TablistVanishIntegrationTest {

    private ServerOSPlugin plugin;
    private TablistPlatformAdapter adapter;
    private RankService rankService;
    private VanishService vanishService;
    private Player viewer;
    private Player vanishedStaff;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.adapter = Mockito.mock(TablistPlatformAdapter.class);
        this.rankService = Mockito.mock(RankService.class);
        this.vanishService = Mockito.mock(VanishService.class);
        this.viewer = Mockito.mock(Player.class);
        this.vanishedStaff = Mockito.mock(Player.class);
        Server server = Mockito.mock(Server.class);
        World world = Mockito.mock(World.class);

        when(plugin.getMessageService()).thenReturn(new MessageService(plugin));
        when(plugin.getServer()).thenReturn(server);

        UUID staffUuid = UUID.randomUUID();
        when(vanishedStaff.getUniqueId()).thenReturn(staffUuid);
        when(vanishedStaff.getName()).thenReturn("ModInVanish");
        when(vanishedStaff.isOnline()).thenReturn(true);
        when(vanishedStaff.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");

        when(viewer.getName()).thenReturn("NormalPlayer");
        when(viewer.isOnline()).thenReturn(true);
        when(viewer.getWorld()).thenReturn(world);

        when(server.getOnlinePlayers()).thenAnswer(inv -> List.of(viewer, vanishedStaff));
        when(server.getMaxPlayers()).thenReturn(50);

        when(vanishService.isVanished(vanishedStaff)).thenReturn(true);
        when(vanishService.canSeeVanished(viewer, 1000)).thenReturn(false);

        EffectiveRank staffRank = new EffectiveRank("Internal", "mod", "Moderator", 500, "[Mod] ", "", Map.of(), false, 0);
        when(rankService.getPlayerEffectiveRank(staffUuid)).thenReturn(CompletableFuture.completedFuture(staffRank));
    }

    @Test
    @DisplayName("Visible player count should exclude vanished players for normal viewers")
    void testVisiblePlayerCountExcludesVanished() {
        HeaderFooterRenderer renderer = new HeaderFooterRenderer(plugin, adapter, vanishService);

        Component rendered = renderer.renderLines(viewer, List.of("Visible: <visible_players>/<max_players>"), "20.00");
        String plain = PlainTextComponentSerializer.plainText().serialize(rendered);

        assertThat(plain).isEqualTo("Visible: 1/50");
    }

    @Test
    @DisplayName("Should prepend vanished tag [V] for vanished players")
    void testVanishedIndicatorBadge() {
        PlayerListRenderer renderer = new PlayerListRenderer(plugin, adapter, rankService, vanishService);

        Component rendered = renderer.renderPlayerListName(vanishedStaff, TablistConfig.defaultDefaults());
        String plain = PlainTextComponentSerializer.plainText().serialize(rendered);

        assertThat(plain).contains("[V]");
        assertThat(plain).contains("ModInVanish");
    }
}
