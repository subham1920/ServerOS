package net.serveros.modules.ranks.unit;

import net.serveros.modules.ranks.model.Rank;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class InternalRankModelTest {

    @Test
    @DisplayName("Should serialize and deserialize internal Rank accurately")
    void testRankSerializationRoundTrip() {
        Rank rank = new Rank(
                "moderator",
                "<gold>Moderator</gold>",
                "<dark_gray>[<gold>Mod<dark_gray>]</dark_gray> ",
                "",
                500,
                "<gold>",
                Set.of("default", "vip"),
                Map.of("serveros.staff.chat", true, "serveros.inventory.view", true, "serveros.admin", false),
                false,
                1000L,
                2000L
        );

        Map<String, Object> serialized = rank.serialize();
        Rank deserialized = Rank.deserialize(serialized);

        assertThat(deserialized).isNotNull();
        assertThat(deserialized.id()).isEqualTo("moderator");
        assertThat(deserialized.displayName()).isEqualTo("<gold>Moderator</gold>");
        assertThat(deserialized.prefix()).isEqualTo("<dark_gray>[<gold>Mod<dark_gray>]</dark_gray> ");
        assertThat(deserialized.weight()).isEqualTo(500);
        assertThat(deserialized.parents()).containsExactlyInAnyOrder("default", "vip");
        assertThat(deserialized.permissions()).containsEntry("serveros.staff.chat", true);
        assertThat(deserialized.permissions()).containsEntry("serveros.admin", false);
        assertThat(deserialized.isDefault()).isFalse();
    }

    @Test
    @DisplayName("Should generate valid default Rank")
    void testDefaultRankCreation() {
        Rank def = Rank.createDefault();
        assertThat(def.id()).isEqualTo("default");
        assertThat(def.isDefault()).isTrue();
        assertThat(def.weight()).isEqualTo(0);
        assertThat(def.permissions()).containsKey("serveros.homes.use");
    }
}
