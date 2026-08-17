package net.serveros.modules.chat.unit;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.service.ServerOSChatRenderer;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ChatRankIntegrationTest {

    private ServerOSPlugin plugin;
    private RankService rankService;
    private Player player;
    private Player viewer;
    private World world;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        rankService = mock(RankService.class);
        player = mock(Player.class);
        viewer = mock(Player.class);
        world = mock(World.class);

        MessageService messageService = new MessageService(plugin);
        when(plugin.getMessageService()).thenReturn(messageService);

        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("OwnerUser");
        when(player.getWorld()).thenReturn(world);
        when(player.getPing()).thenReturn(15);
        when(world.getName()).thenReturn("survival");

        when(viewer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(viewer.getName()).thenReturn("ViewerUser");

        EffectiveRank ownerRank = new EffectiveRank(
                "Owner",
                "owner",
                "Owner",
                1000,
                "<red><bold>[OWNER]</bold></red> ",
                " <dark_gray>(★)</dark_gray>",
                Map.of(),
                false,
                0
        );
        when(rankService.getPlayerEffectiveRank(uuid)).thenReturn(CompletableFuture.completedFuture(ownerRank));
    }

    @Test
    @DisplayName("Should include prefix, suffix, and rank display correctly")
    void testRankPrefixSuffix() {
        ChatConfig config = new ChatConfig(
                true,
                "<rank_prefix><display_name><rank_suffix><gray>: <white><message>",
                Map.of(),
                false,
                java.util.List.of(),
                "",
                false,
                "",
                false,
                "",
                1f,
                1f,
                false,
                "",
                false,
                1000L,
                false,
                10,
                false,
                6,
                70,
                net.serveros.modules.chat.model.ChatCapsAction.BLOCK,
                256,
                false,
                100.0,
                "",
                true
        );

        ServerOSChatRenderer renderer = new ServerOSChatRenderer(plugin, rankService, config, ChatChannel.GLOBAL);
        Component rendered = renderer.render(player, Component.text("OwnerUser"), Component.text("Server rebooting soon!"), viewer);
        String plain = PlainTextComponentSerializer.plainText().serialize(rendered);

        assertThat(plain).contains("[OWNER]");
        assertThat(plain).contains("OwnerUser");
        assertThat(plain).contains("(★)");
        assertThat(plain).contains("Server rebooting soon!");
    }
}
