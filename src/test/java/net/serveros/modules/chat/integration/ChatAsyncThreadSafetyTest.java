package net.serveros.modules.chat.integration;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.service.*;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ChatAsyncThreadSafetyTest {

    private ServerOSPlugin plugin;
    private BukkitScheduler scheduler;
    private ChatPipeline pipeline;
    private Player player;
    private AsyncChatEvent event;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        Server server = mock(Server.class);
        scheduler = mock(BukkitScheduler.class);
        when(plugin.getServer()).thenReturn(server);
        when(server.getScheduler()).thenReturn(scheduler);

        MessageService messageService = new MessageService(plugin);
        when(plugin.getMessageService()).thenReturn(messageService);

        player = mock(Player.class);
        event = mock(AsyncChatEvent.class);
        World world = mock(World.class);

        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("AsyncUser");
        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");

        when(event.getPlayer()).thenReturn(player);
        when(event.message()).thenReturn(Component.text("Testing async thread safety!"));
        when(event.viewers()).thenReturn(new HashSet<>());

        ChatMessageSanitizer sanitizer = new ChatMessageSanitizer();
        ChatPreferencesService prefsService = mock(ChatPreferencesService.class);
        when(prefsService.getPreferences(uuid)).thenReturn(net.serveros.modules.chat.model.ChatPreferences.defaults(uuid));
        ChatIgnoreService ignoreService = new ChatIgnoreService(prefsService);
        MentionService mentionService = new MentionService(plugin, null, prefsService);
        ChatAntiSpamService antiSpamService = new ChatAntiSpamService();
        ChatChannelService channelService = new ChatChannelService(prefsService, ignoreService, null);

        pipeline = new ChatPipeline(
                plugin,
                null,
                null,
                null,
                null,
                sanitizer,
                mentionService,
                antiSpamService,
                channelService
        );
    }

    @Test
    @DisplayName("Should execute pipeline safely from a separate worker thread")
    void testAsyncExecution() throws Exception {
        ChatConfig config = ChatConfig.defaultDefaults();

        CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
            pipeline.process(event, config);
        });

        future.get(); // Wait for completion
        verify(event).renderer(any());
    }
}
