package net.serveros.modules.players.integration;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.players.listener.PlayerLoginListener;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.model.PunishmentType;
import net.serveros.modules.players.punishment.service.PunishmentService;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Collections;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

class PlayerLoginBanTest {

    private ServerOSPlugin plugin;
    private PunishmentService punishmentService;
    private MessageService messageService;
    private PlayerLoginListener loginListener;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        punishmentService = Mockito.mock(PunishmentService.class);
        messageService = Mockito.mock(MessageService.class);

        when(plugin.getMessageService()).thenReturn(messageService);
        when(messageService.parseRaw(any())).thenReturn(Component.text("Banned"));

        loginListener = new PlayerLoginListener(plugin, punishmentService);
    }

    @Test
    @DisplayName("Should disallow connection when player has active permanent ban")
    void shouldDisallowBannedPlayer() {
        UUID bannedUuid = UUID.randomUUID();
        Punishment ban = Punishment.create(bannedUuid, "BannedPlayer", null, "Console", PunishmentType.BAN, "Griefing", -1L);

        when(punishmentService.loadPunishments(bannedUuid)).thenReturn(CompletableFuture.completedFuture(Collections.singletonList(ban)));
        when(punishmentService.getActiveBan(bannedUuid)).thenReturn(Optional.of(ban));
        when(punishmentService.buildBanMessage(ban)).thenReturn(Component.text("You are banned."));

        AsyncPlayerPreLoginEvent event = Mockito.mock(AsyncPlayerPreLoginEvent.class);
        when(event.getUniqueId()).thenReturn(bannedUuid);
        when(event.getName()).thenReturn("BannedPlayer");

        AtomicReference<AsyncPlayerPreLoginEvent.Result> result = new AtomicReference<>(AsyncPlayerPreLoginEvent.Result.ALLOWED);
        doAnswer(inv -> {
            result.set(inv.getArgument(0));
            return null;
        }).when(event).disallow(any(AsyncPlayerPreLoginEvent.Result.class), any(Component.class));

        when(event.getLoginResult()).thenAnswer(inv -> result.get());

        loginListener.onPreLogin(event);

        assertEquals(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, event.getLoginResult());
    }

    @Test
    @DisplayName("Should allow connection when player has no active ban")
    void shouldAllowCleanPlayer() {
        UUID cleanUuid = UUID.randomUUID();

        when(punishmentService.loadPunishments(cleanUuid)).thenReturn(CompletableFuture.completedFuture(Collections.emptyList()));
        when(punishmentService.getActiveBan(cleanUuid)).thenReturn(Optional.empty());

        AsyncPlayerPreLoginEvent event = Mockito.mock(AsyncPlayerPreLoginEvent.class);
        when(event.getUniqueId()).thenReturn(cleanUuid);
        when(event.getName()).thenReturn("CleanPlayer");

        AtomicReference<AsyncPlayerPreLoginEvent.Result> result = new AtomicReference<>(AsyncPlayerPreLoginEvent.Result.ALLOWED);
        when(event.getLoginResult()).thenAnswer(inv -> result.get());

        loginListener.onPreLogin(event);

        assertEquals(AsyncPlayerPreLoginEvent.Result.ALLOWED, event.getLoginResult());
    }
}
