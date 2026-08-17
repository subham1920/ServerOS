package net.serveros.modules.players.integration;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import net.serveros.modules.players.listener.PlayerChatListener;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.model.PunishmentType;
import net.serveros.modules.players.punishment.service.PunishmentService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

class PlayerChatMuteTest {

    private ServerOSPlugin plugin;
    private PunishmentService punishmentService;
    private PlayerFreezeService freezeService;
    private MessageService messageService;
    private PlayerChatListener chatListener;
    private Player player;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        punishmentService = Mockito.mock(PunishmentService.class);
        freezeService = Mockito.mock(PlayerFreezeService.class);
        messageService = Mockito.mock(MessageService.class);
        player = Mockito.mock(Player.class);

        when(plugin.getMessageService()).thenReturn(messageService);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());

        chatListener = new PlayerChatListener(plugin, punishmentService, freezeService);
    }

    @Test
    @DisplayName("Should cancel chat event when player is actively muted")
    void shouldCancelMutedPlayerChat() {
        when(punishmentService.isMuted(player.getUniqueId())).thenReturn(true);
        Punishment mute = Punishment.create(player.getUniqueId(), "MutedPlayer", null, "Console", PunishmentType.MUTE, "Spam", -1L);
        when(punishmentService.getActiveMute(player.getUniqueId())).thenReturn(Optional.of(mute));

        AsyncChatEvent event = Mockito.mock(AsyncChatEvent.class);
        when(event.getPlayer()).thenReturn(player);
        AtomicBoolean cancelled = new AtomicBoolean(false);
        doAnswer(inv -> { cancelled.set(inv.getArgument(0)); return null; }).when(event).setCancelled(anyBoolean());
        when(event.isCancelled()).thenAnswer(inv -> cancelled.get());

        chatListener.onChat(event);

        assertTrue(event.isCancelled());
    }

    @Test
    @DisplayName("Should cancel chat event when player is frozen")
    void shouldCancelFrozenPlayerChat() {
        when(freezeService.isFrozen(player)).thenReturn(true);

        AsyncChatEvent event = Mockito.mock(AsyncChatEvent.class);
        when(event.getPlayer()).thenReturn(player);
        AtomicBoolean cancelled = new AtomicBoolean(false);
        doAnswer(inv -> { cancelled.set(inv.getArgument(0)); return null; }).when(event).setCancelled(anyBoolean());
        when(event.isCancelled()).thenAnswer(inv -> cancelled.get());

        chatListener.onChat(event);

        assertTrue(event.isCancelled());
    }
}
