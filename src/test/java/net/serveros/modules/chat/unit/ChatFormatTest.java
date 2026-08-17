package net.serveros.modules.chat.unit;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.core.message.PlaceholderRegistry;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ChatFormatTest {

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
        when(player.getName()).thenReturn("Steve");
        when(player.getWorld()).thenReturn(world);
        when(player.getPing()).thenReturn(45);
        when(world.getName()).thenReturn("world");

        when(viewer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(viewer.getName()).thenReturn("Alex");
        when(viewer.hasPermission(any(String.class))).thenReturn(false);

        EffectiveRank rank = new EffectiveRank("Admin", "admin", "Admin", 100, "[Admin] ", "", Map.of(), false, 0);
        when(rankService.getPlayerEffectiveRank(uuid)).thenReturn(CompletableFuture.completedFuture(rank));
    }

    @Test
    @DisplayName("Should render default format with rank prefix, display name, and message")
    void testDefaultFormatRendering() {
        ChatConfig config = ChatConfig.defaultDefaults();
        ServerOSChatRenderer renderer = new ServerOSChatRenderer(plugin, rankService, config, ChatChannel.GLOBAL);

        Component rendered = renderer.render(player, Component.text("Steve"), Component.text("Hello world!"), viewer);
        String plain = PlainTextComponentSerializer.plainText().serialize(rendered);

        assertThat(plain).contains("[Admin]");
        assertThat(plain).contains("Steve");
        assertThat(plain).contains("Hello world!");
    }

    @Test
    @DisplayName("Should render per-rank format when configured")
    void testRankFormatRendering() {
        ChatConfig config = new ChatConfig(
                true,
                "<rank_prefix><display_name><gray>: <white><message>",
                Map.of("admin", "<red>[VIP-ADMIN]</red> <display_name> >> <message>"),
                true,
                java.util.List.of(),
                "/msg <player> ",
                true,
                "<yellow>@<player></yellow>",
                true,
                "BLOCK_NOTE_BLOCK_BELL",
                1.0f,
                1.5f,
                true,
                "Alert",
                true,
                1000L,
                true,
                10,
                true,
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
        Component rendered = renderer.render(player, Component.text("Steve"), Component.text("Testing 123"), viewer);
        String plain = PlainTextComponentSerializer.plainText().serialize(rendered);

        assertThat(plain).contains("[VIP-ADMIN]");
        assertThat(plain).contains("Steve >> Testing 123");
    }
}
