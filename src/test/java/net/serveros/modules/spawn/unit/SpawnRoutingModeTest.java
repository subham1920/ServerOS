package net.serveros.modules.spawn.unit;

import net.serveros.modules.spawn.model.SpawnRoutingMode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpawnRoutingModeTest {

    @Test
    @DisplayName("Should parse SpawnRoutingMode case-insensitively and handle hyphens")
    void shouldParseRoutingModes() {
        assertEquals(SpawnRoutingMode.GLOBAL_FIRST, SpawnRoutingMode.fromString("GLOBAL_FIRST"));
        assertEquals(SpawnRoutingMode.GLOBAL_FIRST, SpawnRoutingMode.fromString("global_first"));
        assertEquals(SpawnRoutingMode.GLOBAL_FIRST, SpawnRoutingMode.fromString("global-first"));

        assertEquals(SpawnRoutingMode.WORLD_FIRST, SpawnRoutingMode.fromString("WORLD_FIRST"));
        assertEquals(SpawnRoutingMode.WORLD_FIRST, SpawnRoutingMode.fromString("world_first"));
        assertEquals(SpawnRoutingMode.WORLD_FIRST, SpawnRoutingMode.fromString("world-first"));

        assertEquals(SpawnRoutingMode.GLOBAL_FIRST, SpawnRoutingMode.fromString("unknown"));
        assertEquals(SpawnRoutingMode.GLOBAL_FIRST, SpawnRoutingMode.fromString(null));
        assertEquals(SpawnRoutingMode.GLOBAL_FIRST, SpawnRoutingMode.fromString(""));
    }
}
