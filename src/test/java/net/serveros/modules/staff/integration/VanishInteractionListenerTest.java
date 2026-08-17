package net.serveros.modules.staff.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.staff.listener.StaffVanishListener;
import net.serveros.modules.staff.service.StaffNotificationService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.entity.Item;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VanishInteractionListenerTest {

    private VanishService vanishService;
    private StaffVanishListener vanishListener;
    private Player vanishedPlayer;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        vanishService = Mockito.mock(VanishService.class);
        StaffNotificationService notificationService = Mockito.mock(StaffNotificationService.class);

        vanishedPlayer = Mockito.mock(Player.class);
        when(vanishService.isVanished(vanishedPlayer)).thenReturn(true);

        vanishListener = new StaffVanishListener(plugin, vanishService, notificationService);
    }

    @Test
    @DisplayName("Should cancel item pickup for vanished player")
    void shouldCancelPickup() {
        EntityPickupItemEvent event = Mockito.mock(EntityPickupItemEvent.class);
        when(event.getEntity()).thenReturn(vanishedPlayer);

        vanishListener.onPickupItem(event);
        verify(event).setCancelled(true);
    }

    @Test
    @DisplayName("Should cancel damage for vanished player")
    void shouldCancelDamage() {
        EntityDamageEvent event = Mockito.mock(EntityDamageEvent.class);
        when(event.getEntity()).thenReturn(vanishedPlayer);

        vanishListener.onEntityDamage(event);
        verify(event).setCancelled(true);
    }

    @Test
    @DisplayName("Should cancel monster targeting for vanished player")
    void shouldCancelMobTarget() {
        EntityTargetLivingEntityEvent event = Mockito.mock(EntityTargetLivingEntityEvent.class);
        when(event.getTarget()).thenReturn(vanishedPlayer);

        vanishListener.onMobTarget(event);
        verify(event).setCancelled(true);
    }
}
