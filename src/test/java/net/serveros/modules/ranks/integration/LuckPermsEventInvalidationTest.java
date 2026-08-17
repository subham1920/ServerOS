package net.serveros.modules.ranks.integration;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.event.EventBus;
import net.luckperms.api.event.EventSubscription;
import net.luckperms.api.event.user.UserDataRecalculateEvent;
import net.luckperms.api.model.user.User;
import net.serveros.modules.ranks.listener.LuckPermsEventListener;
import net.serveros.modules.ranks.service.RankService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.UUID;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LuckPermsEventInvalidationTest {

    @Test
    @DisplayName("Should invalidate player cache upon UserDataRecalculateEvent")
    @SuppressWarnings("unchecked")
    void testUserDataRecalculateInvalidation() {
        LuckPerms lp = Mockito.mock(LuckPerms.class);
        EventBus bus = Mockito.mock(EventBus.class);
        RankService rankService = Mockito.mock(RankService.class);

        when(lp.getEventBus()).thenReturn(bus);
        when(bus.subscribe(Mockito.any(), Mockito.any())).thenReturn(Mockito.mock(EventSubscription.class));

        LuckPermsEventListener listener = new LuckPermsEventListener(lp, rankService);
        listener.register();

        ArgumentCaptor<Consumer<UserDataRecalculateEvent>> captor = ArgumentCaptor.forClass(Consumer.class);
        verify(bus).subscribe(eq(UserDataRecalculateEvent.class), captor.capture());

        UUID targetUuid = UUID.randomUUID();
        UserDataRecalculateEvent mockEvent = Mockito.mock(UserDataRecalculateEvent.class);
        User mockUser = Mockito.mock(User.class);
        when(mockEvent.getUser()).thenReturn(mockUser);
        when(mockUser.getUniqueId()).thenReturn(targetUuid);

        captor.getValue().accept(mockEvent);

        verify(rankService).invalidatePlayerCache(targetUuid);
    }
}
