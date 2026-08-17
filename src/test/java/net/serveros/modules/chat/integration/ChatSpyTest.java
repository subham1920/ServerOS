package net.serveros.modules.chat.integration;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.service.ServerOSChatRenderer;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.Location;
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

class ChatSpyTest {

    private ServerOSPlugin plugin;
    private RankService rankService;
    private Player sender;
    private Player nearbyViewer;
    private Player spyViewer;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        rankService = mock(RankService.class);
        MessageService messageService = new MessageService(plugin);
        when(plugin.getMessageService()).thenReturn(messageService);

        World world = mock(World.class);
        when(world.getName()).thenReturn("world");

        sender = mock(Player.class);
        when(sender.getUniqueId()).thenReturn(UUID.randomUUID());
        when(sender.getName()).thenReturn("LocalSender");
        when(sender.getWorld()).thenReturn(world);
        when(sender.getLocation()).thenReturn(new Location(world, 0, 64, 0));
        when(sender.getPing()).thenReturn(20);

        nearbyViewer = mock(Player.class);
        when(nearbyViewer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(nearbyViewer.getName()).thenReturn("NearbyUser");
        when(nearbyViewer.getWorld()).thenReturn(world);
        when(nearbyViewer.getLocation()).thenReturn(new Location(world, 10, 64, 0));
        when(nearbyViewer.hasPermission("serveros.chat.spy")).thenReturn(false);

        spyViewer = mock(Player.class);
        when(spyViewer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(spyViewer.getName()).thenReturn("StaffSpy");
        when(spyViewer.getWorld()).thenReturn(world);
        when(spyViewer.getLocation()).thenReturn(new Location(world, 500, 64, 0)); // 500 blocks away
        when(spyViewer.hasPermission("serveros.chat.spy")).thenReturn(true);

        EffectiveRank rank = new EffectiveRank("Member", "member", "Member", 0, "", "", Map.of(), false, 0);
        when(rankService.getPlayerEffectiveRank(any())).thenReturn(CompletableFuture.completedFuture(rank));
    }

    @Test
    @DisplayName("Spy viewer out of range should see [SPY] prefix on local chat")
    void testSpyPrefixForFarStaff() {
        ChatConfig config = new ChatConfig(
                true,
                "<display_name><gray>: <white><message>",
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
                true,
                100.0,
                "[L] <display_name><gray>: <white><message>",
                true
        );

        ServerOSChatRenderer renderer = new ServerOSChatRenderer(plugin, rankService, config, ChatChannel.LOCAL);

        // Render for nearby viewer
        Component nearbyRender = renderer.render(sender, Component.text("LocalSender"), Component.text("Secret talk"), nearbyViewer);
        String nearbyPlain = PlainTextComponentSerializer.plainText().serialize(nearbyRender);
        assertThat(nearbyPlain).doesNotContain("[SPY]");
        assertThat(nearbyPlain).contains("[L] LocalSender: Secret talk");

        // Render for spy viewer
        Component spyRender = renderer.render(sender, Component.text("LocalSender"), Component.text("Secret talk"), spyViewer);
        String spyPlain = PlainTextComponentSerializer.plainText().serialize(spyRender);
        assertThat(spyPlain).contains("[SPY]");
        assertThat(spyPlain).contains("[L] LocalSender: Secret talk");
    }
}
