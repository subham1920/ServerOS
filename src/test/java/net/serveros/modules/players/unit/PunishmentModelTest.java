package net.serveros.modules.players.unit;

import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.model.PunishmentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PunishmentModelTest {

    @Test
    @DisplayName("Should serialize and deserialize Punishment record correctly")
    void shouldSerializeAndDeserializePunishment() {
        UUID punishmentId = UUID.randomUUID();
        UUID targetUuid = UUID.randomUUID();
        UUID actorUuid = UUID.randomUUID();
        long now = System.currentTimeMillis();

        Punishment p = new Punishment(
                punishmentId,
                targetUuid,
                "TargetPlayer",
                actorUuid,
                "AdminSubham",
                PunishmentType.TEMP_BAN,
                "Griefing spawn area",
                now,
                now + 3600000L,
                true,
                null,
                null,
                0L
        );

        assertTrue(p.isEffective());
        assertFalse(p.isPermanent());
        assertFalse(p.isExpired());

        Map<String, Object> serialized = p.serialize();
        assertNotNull(serialized);
        assertEquals("TEMP_BAN", serialized.get("type"));
        assertEquals("TargetPlayer", serialized.get("targetName"));

        Punishment deserialized = Punishment.deserialize(serialized);
        assertNotNull(deserialized);
        assertEquals(p.punishmentId(), deserialized.punishmentId());
        assertEquals(p.targetUuid(), deserialized.targetUuid());
        assertEquals(p.type(), deserialized.type());
        assertEquals(p.reason(), deserialized.reason());
        assertTrue(deserialized.isEffective());
    }

    @Test
    @DisplayName("Should distinguish permanent from temporary punishments and calculate expiration accurately")
    void shouldHandlePermanentAndExpiration() {
        UUID targetUuid = UUID.randomUUID();
        Punishment permBan = Punishment.create(targetUuid, "Target", null, "Console", PunishmentType.BAN, "Hacking", -1L);
        assertTrue(permBan.isPermanent());
        assertFalse(permBan.isExpired());
        assertTrue(permBan.isEffective());

        Punishment expiredMute = new Punishment(
                UUID.randomUUID(), targetUuid, "Target", null, "Console",
                PunishmentType.TEMP_MUTE, "Spam", System.currentTimeMillis() - 10000L, System.currentTimeMillis() - 1000L,
                true, null, null, 0L
        );
        assertFalse(expiredMute.isPermanent());
        assertTrue(expiredMute.isExpired());
        assertFalse(expiredMute.isEffective());
    }

    @Test
    @DisplayName("Should handle unrevoked and revoked states properly")
    void shouldHandleRevocation() {
        UUID targetUuid = UUID.randomUUID();
        UUID staffUuid = UUID.randomUUID();
        Punishment mute = Punishment.create(targetUuid, "Target", staffUuid, "Staff", PunishmentType.MUTE, "Toxicity", -1L);
        assertTrue(mute.isEffective());

        Punishment revoked = mute.withRevoked(staffUuid, "Pardoned on appeal");
        assertFalse(revoked.active());
        assertFalse(revoked.isEffective());
        assertEquals(staffUuid, revoked.revokedByUuid());
        assertEquals("Pardoned on appeal", revoked.revokedReason());
    }
}
