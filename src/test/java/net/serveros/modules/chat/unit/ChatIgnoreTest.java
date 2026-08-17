package net.serveros.modules.chat.unit;

import net.kyori.adventure.audience.Audience;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.model.ChatPreferences;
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

class ChatIgnoreTest {

    private ChatPreferencesService preferencesService;
    private ChatIgnoreService ignoreService;
    private ChatChannelService channelService;
    private Player sender;
    private Player viewerNormal;
    private Player viewerIgnoring;
    private Player viewerSpy;
    private UUID senderUuid;
    private UUID normalUuid;
    private UUID ignoringUuid;
    private UUID spyUuid;

    @BeforeEach
    void setUp() {
        preferencesService = mock(ChatPreferencesService.class);
        ignoreService = new ChatIgnoreService(preferencesService);
        channelService = new ChatChannelService(preferencesService, ignoreService, null);

        sender = mock(Player.class);
        viewerNormal = mock(Player.class);
        viewerIgnoring = mock(Player.class);
        viewerSpy = mock(Player.class);

        senderUuid = UUID.randomUUID();
        normalUuid = UUID.randomUUID();
        ignoringUuid = UUID.randomUUID();
        spyUuid = UUID.randomUUID();

        World world = mock(World.class);
        Location loc = new Location(world, 0, 64, 0);

        when(sender.getUniqueId()).thenReturn(senderUuid);
        when(sender.getLocation()).thenReturn(loc);

        when(viewerNormal.getUniqueId()).thenReturn(normalUuid);
        when(viewerNormal.getLocation()).thenReturn(loc);
        when(viewerNormal.hasPermission("serveros.chat.spy")).thenReturn(false);

        when(viewerIgnoring.getUniqueId()).thenReturn(ignoringUuid);
        when(viewerIgnoring.getLocation()).thenReturn(loc);
        when(viewerIgnoring.hasPermission("serveros.chat.spy")).thenReturn(false);

        when(viewerSpy.getUniqueId()).thenReturn(spyUuid);
        when(viewerSpy.getLocation()).thenReturn(loc);
        when(viewerSpy.hasPermission("serveros.chat.spy")).thenReturn(true);

        when(preferencesService.getPreferences(normalUuid)).thenReturn(ChatPreferences.defaults(normalUuid));
        when(preferencesService.getPreferences(ignoringUuid)).thenReturn(new ChatPreferences(ignoringUuid, ChatChannel.GLOBAL, true, Set.of(senderUuid)));
        when(preferencesService.getPreferences(spyUuid)).thenReturn(new ChatPreferences(spyUuid, ChatChannel.GLOBAL, true, Set.of(senderUuid)));
    }

    @Test
    @DisplayName("Should remove ignoring player from viewers while retaining normal player and sender")
    void testIgnoreFiltering() {
        Set<Audience> viewers = new HashSet<>(Set.of(sender, viewerNormal, viewerIgnoring));
        ChatConfig config = ChatConfig.defaultDefaults();

        channelService.filterViewers(sender, viewers, ChatChannel.GLOBAL, config);

        assertThat(viewers).contains(sender);
        assertThat(viewers).contains(viewerNormal);
        assertThat(viewers).doesNotContain(viewerIgnoring);
    }

    @Test
    @DisplayName("Staff spy viewer should receive message even if they ignored the sender")
    void testSpyBypassesIgnore() {
        Set<Audience> viewers = new HashSet<>(Set.of(sender, viewerSpy));
        ChatConfig config = ChatConfig.defaultDefaults();

        channelService.filterViewers(sender, viewers, ChatChannel.GLOBAL, config);

        assertThat(viewers).contains(viewerSpy);
    }
}
