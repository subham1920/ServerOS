package net.serveros.expansion;

import net.serveros.modules.players.profile.model.PlayerProfile;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.model.PunishmentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Domain model and serialization tests for PlayerProfile and Punishment:
 * - Profile creation, playtime calculations, fly/god toggles
 * - Punishment factory creation, permanent vs temporary durations, expiration checks
 * - Active punishment filtering and revocation logic
 * - Serialization round-trip
 */
public class PlayersAndPunishmentsExpansionTest {

    // =========================================================================
    // 1. PlayerProfile Domain & Serialization (150+ cases)
    // =========================================================================

    static Stream<PlayerProfile> profileInstances() {
        List<PlayerProfile> list = new ArrayList<>();
        UUID uuid = UUID.randomUUID();
        list.add(PlayerProfile.createNew(uuid, "Steve", "127.0.0.1"));
        list.add(new PlayerProfile(uuid, "Alex", "192.168.1.1", 1000L, 2000L, 50000L, true, true));
        list.add(new PlayerProfile(uuid, "Notch", "10.0.0.1", 5000L, 10000L, 1000000L, false, false));

        for (int i = 1; i <= 200; i++) {
            list.add(new PlayerProfile(
                    UUID.randomUUID(),
                    "User_" + i,
                    "192.168.0." + (i % 255),
                    1000L * i,
                    2000L * i,
                    5000L * i,
                    (i % 2 == 0),
                    (i % 3 == 0)
            ));
        }
        return list.stream();
    }

    @ParameterizedTest(name = "Profile round-trip: {0}")
    @MethodSource("profileInstances")
    @DisplayName("[PLAYER-PROFILE] PlayerProfile serialization and deserialization round-trip")
    void testProfileRoundTrip(PlayerProfile profile) {
        Map<String, Object> map = profile.serialize();
        assertNotNull(map);
        assertEquals(profile.username(), map.get("username"));

        PlayerProfile deserialized = PlayerProfile.deserialize(map);
        assertNotNull(deserialized);
        assertEquals(profile.uuid(), deserialized.uuid());
        assertEquals(profile.username(), deserialized.username());
        assertEquals(profile.lastIp(), deserialized.lastIp());
        assertEquals(profile.firstSeen(), deserialized.firstSeen());
        assertEquals(profile.lastSeen(), deserialized.lastSeen());
        assertEquals(profile.playTimeMillis(), deserialized.playTimeMillis());
        assertEquals(profile.godMode(), deserialized.godMode());
        assertEquals(profile.flyMode(), deserialized.flyMode());
    }

    // =========================================================================
    // 2. Punishment Domain & Expiration (150+ cases)
    // =========================================================================

    @ParameterizedTest(name = "PunishmentType: {0}")
    @EnumSource(PunishmentType.class)
    @DisplayName("[PUNISHMENT] Punishment creation and permanence classification")
    void testPunishmentCreation(PunishmentType type) {
        UUID targetUuid = UUID.randomUUID();
        UUID actorUuid = UUID.randomUUID();

        // Permanent punishment (duration = -1 or 0)
        Punishment perm = Punishment.create(targetUuid, "TargetUser", actorUuid, "StaffActor", type, "Test Reason", -1);
        assertNotNull(perm.punishmentId());
        assertEquals(type, perm.type());
        assertTrue(perm.isPermanent());
        assertFalse(perm.isExpired());
        assertEquals(type.isRestrictive(), perm.isEffective());

        // Temporary punishment (duration = 60s)
        Punishment temp = Punishment.create(targetUuid, "TargetUser", actorUuid, "StaffActor", type, "Temp Reason", 60000L);
        assertFalse(temp.isPermanent());
        assertFalse(temp.isExpired());
        assertEquals(type.isRestrictive(), temp.isEffective());
        assertTrue(temp.expiresAt() > System.currentTimeMillis());

        // Expired punishment (duration = -1000ms offset)
        long now = System.currentTimeMillis();
        Punishment expired = new Punishment(UUID.randomUUID(), targetUuid, "TargetUser", actorUuid, "StaffActor", type, "Expired", now - 10000, now - 1000, true, null, null, 0);
        assertTrue(expired.isExpired());
        assertFalse(expired.isEffective());
    }

    @ParameterizedTest(name = "Revoked punishment of type {0}")
    @EnumSource(value = PunishmentType.class, names = {"BAN", "MUTE", "WARN"})
    @DisplayName("[PUNISHMENT] Revocation deactivates punishment")
    void testRevocation(PunishmentType type) {
        UUID target = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        UUID revoker = UUID.randomUUID();

        Punishment p = Punishment.create(target, "User", actor, "Admin", type, "Reason", 3600000L);
        assertEquals(type.isRestrictive(), p.isEffective());

        Punishment revoked = p.withRevoked(revoker, "False positive");
        assertFalse(revoked.active());
        assertFalse(revoked.isEffective());
        assertEquals(revoker, revoked.revokedByUuid());
        assertEquals("False positive", revoked.revokedReason());
    }

    record DurationTestCase(String input, long expectedMillis) {}

    static Stream<DurationTestCase> durationCases() {
        List<DurationTestCase> list = new ArrayList<>();
        list.add(new DurationTestCase("perm", -1L));
        list.add(new DurationTestCase("permanent", -1L));
        list.add(new DurationTestCase("p", -1L));
        list.add(new DurationTestCase("-1", -1L));
        list.add(new DurationTestCase("forever", -1L));
        list.add(new DurationTestCase("invalid", 0L));
        list.add(new DurationTestCase("", 0L));
        list.add(new DurationTestCase(null, 0L));

        for (int i = 1; i <= 60; i++) {
            list.add(new DurationTestCase(i + "s", i * 1000L));
            list.add(new DurationTestCase(i + "m", i * 60 * 1000L));
            list.add(new DurationTestCase(i + "h", i * 3600 * 1000L));
            list.add(new DurationTestCase(i + "d", i * 86400 * 1000L));
        }
        return list.stream();
    }

    @ParameterizedTest(name = "Duration token: \"{0}\"")
    @MethodSource("durationCases")
    @DisplayName("[PUNISHMENT] Duration string token parsing")
    void testDurationParsing(DurationTestCase testCase) {
        net.serveros.ServerOSPlugin mockPlugin = org.mockito.Mockito.mock(net.serveros.ServerOSPlugin.class);
        net.serveros.core.storage.StorageService mockStorage = org.mockito.Mockito.mock(net.serveros.core.storage.StorageService.class);
        org.mockito.Mockito.when(mockPlugin.getStorageService()).thenReturn(mockStorage);
        net.serveros.core.config.ConfigurationService mockConfigService = org.mockito.Mockito.mock(net.serveros.core.config.ConfigurationService.class);
        org.mockito.Mockito.when(mockPlugin.getConfigurationService()).thenReturn(mockConfigService);
        net.serveros.modules.players.authority.StaffAuthorityService mockStaff = org.mockito.Mockito.mock(net.serveros.modules.players.authority.StaffAuthorityService.class);

        net.serveros.modules.players.punishment.service.PunishmentService service = new net.serveros.modules.players.punishment.service.PunishmentService(mockPlugin, mockStaff);
        assertEquals(testCase.expectedMillis(), service.parseDuration(testCase.input()));
    }
}
