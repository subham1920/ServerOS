package net.serveros.modules.tablist.unit;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.tablist.adapter.TablistPlatformAdapter;
import net.serveros.modules.tablist.model.TablistConfig;
import net.serveros.modules.tablist.service.PlayerListRenderer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TablistRankFormattingTest {

    private ServerOSPlugin plugin;
    private TablistPlatformAdapter adapter;
    private RankService rankService;
    private PlayerListRenderer renderer;
    private Player player;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.adapter = Mockito.mock(TablistPlatformAdapter.class);
        this.rankService = Mockito.mock(RankService.class);
        this.player = Mockito.mock(Player.class);
        World world = Mockito.mock(World.class);

        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("AdminAlex");
        when(player.isOnline()).thenReturn(true);
        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");
        when(player.hasPermission("serveros.staff.mode")).thenReturn(true);
        when(adapter.getPing(player)).thenReturn(25);

        EffectiveRank rank = new EffectiveRank("LuckPerms", "admin", "Admin", 900, "[Admin] ", " *", Map.of(), false, 0);
        when(rankService.getPlayerEffectiveRank(uuid)).thenReturn(CompletableFuture.completedFuture(rank));

        this.renderer = new PlayerListRenderer(plugin, adapter, rankService, null);
    }

    @Test
    @DisplayName("Should render full rank prefix, suffix, and staff badge")
    void testRankFormatting() {
        TablistConfig config = TablistConfig.defaultDefaults();
        Component component = renderer.renderPlayerListName(player, config);
        String plain = PlainTextComponentSerializer.plainText().serialize(component);

        assertThat(plain).contains("[STAFF]");
        assertThat(plain).contains("[Admin]");
        assertThat(plain).contains("AdminAlex");
        assertThat(plain).contains("*");
    }
}
