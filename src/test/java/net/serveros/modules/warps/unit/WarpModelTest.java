package net.serveros.modules.warps.unit;

import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.model.WarpAccessType;
import org.bukkit.Material;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WarpModelTest {

    @Test
    @DisplayName("Should serialize and deserialize Warp correctly")
    void shouldSerializeAndDeserializeWarp() {
        UUID warpId = UUID.randomUUID();
        UUID creatorUuid = UUID.randomUUID();
        UUID worldUuid = UUID.randomUUID();
        long now = System.currentTimeMillis();

        Warp warp = new Warp(
                warpId,
                creatorUuid,
                "Subham",
                "Shopping District",
                "Main player market area.",
                Material.EMERALD,
                worldUuid,
                "world",
                150.5,
                64.0,
                -300.25,
                90.0f,
                0.0f,
                now,
                now,
                WarpAccessType.PUBLIC,
                null
        );

        assertEquals("shopping district", warp.getNormalizedName());

        Map<String, Object> serialized = warp.serialize();
        assertNotNull(serialized);
        assertEquals("Shopping District", serialized.get("name"));
        assertEquals("EMERALD", serialized.get("icon"));

        Warp deserialized = Warp.deserialize(serialized);
        assertNotNull(deserialized);
        assertEquals(warp.warpId(), deserialized.warpId());
        assertEquals(warp.creatorUuid(), deserialized.creatorUuid());
        assertEquals(warp.name(), deserialized.name());
        assertEquals(warp.description(), deserialized.description());
        assertEquals(warp.icon(), deserialized.icon());
        assertEquals(warp.worldUuid(), deserialized.worldUuid());
        assertEquals(warp.x(), deserialized.x(), 0.001);
        assertEquals(warp.y(), deserialized.y(), 0.001);
        assertEquals(warp.z(), deserialized.z(), 0.001);
        assertEquals(WarpAccessType.PUBLIC, deserialized.accessType());
    }

    @Test
    @DisplayName("Should handle immutable modifications with metadata and location")
    void shouldHandleImmutableModifications() {
        Warp warp = new Warp(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Subham",
                "Spawn",
                "Server spawn",
                Material.BEACON,
                UUID.randomUUID(),
                "world",
                0.5, 64.0, 0.5, 0.0f, 0.0f,
                1000L, 1000L,
                WarpAccessType.PUBLIC,
                null
        );

        Warp updated = warp.withMetadata("Updated spawn description", Material.NETHER_STAR, WarpAccessType.ADMIN_ONLY, "serveros.warps.admin");
        assertEquals("Updated spawn description", updated.description());
        assertEquals(Material.NETHER_STAR, updated.icon());
        assertEquals(WarpAccessType.ADMIN_ONLY, updated.accessType());
        assertEquals("serveros.warps.admin", updated.customPermission());
        assertTrue(updated.lastModified() >= warp.lastModified());
    }
}
