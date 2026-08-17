package net.serveros.modules.chat.unit;

import net.kyori.adventure.audience.Audience;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.service.ChatChannelService;
import net.serveros.modules.chat.service.ChatIgnoreService;
import net.serveros.modules.chat.service.ChatPreferencesService;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ChatChannelTest {

    private ChatChannelService channelService;
    private Player sender;
    private Player nearbyViewer;
    private Player farViewer;
    private Player otherWorldViewer;

    @BeforeEach
    void setUp() {
        ChatPreferencesService prefs = mock(ChatPreferencesService.class);
        when(prefs.getPreferences(any())).thenReturn(net.serveros.modules.chat.model.ChatPreferences.defaults(UUID.randomUUID()));
        ChatIgnoreService ignore = new ChatIgnoreService(prefs);
        channelService = new ChatChannelService(prefs, ignore, null);

        World world1 = mock(World.class);
        World world2 = mock(World.class);

        sender = mock(Player.class);
        nearbyViewer = mock(Player.class);
        farViewer = mock(Player.class);
        otherWorldViewer = mock(Player.class);

        when(sender.getUniqueId()).thenReturn(UUID.randomUUID());
        when(sender.getLocation()).thenReturn(new Location(world1, 0, 64, 0));

        when(nearbyViewer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(nearbyViewer.getLocation()).thenReturn(new Location(world1, 30, 64, 0)); // 30 blocks away
        when(nearbyViewer.hasPermission("serveros.chat.spy")).thenReturn(false);

        when(farViewer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(farViewer.getLocation()).thenReturn(new Location(world1, 200, 64, 0)); // 200 blocks away
        when(farViewer.hasPermission("serveros.chat.spy")).thenReturn(false);

        when(otherWorldViewer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(otherWorldViewer.getLocation()).thenReturn(new Location(world2, 0, 64, 0)); // different world
        when(otherWorldViewer.hasPermission("serveros.chat.spy")).thenReturn(false);
    }

    @Test
    @DisplayName("Local channel should filter out far viewers and other-world viewers")
    void testLocalProximityFiltering() {
        Set<Audience> viewers = new HashSet<>(Set.of(sender, nearbyViewer, farViewer, otherWorldViewer));
        ChatConfig config = new ChatConfig(
                true, "", java.util.Map.of(), false, java.util.List.of(), "",
                false, "", false, "", 1f, 1f, false, "",
                false, 1000L, false, 10,
                false, 6, 70, net.serveros.modules.chat.model.ChatCapsAction.BLOCK,
                256, true, 100.0, "", true
        );

        channelService.filterViewers(sender, viewers, ChatChannel.LOCAL, config);

        assertThat(viewers).contains(sender);
        assertThat(viewers).contains(nearbyViewer);
        assertThat(viewers).doesNotContain(farViewer);
        assertThat(viewers).doesNotContain(otherWorldViewer);
    }
}
