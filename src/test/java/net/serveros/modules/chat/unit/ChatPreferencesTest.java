package net.serveros.modules.chat.unit;

import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatPreferences;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ChatPreferencesTest {

    @Test
    @DisplayName("Should serialize and deserialize ChatPreferences correctly")
    void testSerializationRoundTrip() {
        UUID playerUuid = UUID.randomUUID();
        UUID ignoredUuid1 = UUID.randomUUID();
        UUID ignoredUuid2 = UUID.randomUUID();

        ChatPreferences original = new ChatPreferences(
                playerUuid,
                ChatChannel.LOCAL,
                false,
                Set.of(ignoredUuid1, ignoredUuid2)
        );

        Map<String, Object> serialized = original.serialize();
        ChatPreferences deserialized = ChatPreferences.deserialize(serialized);

        assertThat(deserialized.playerUuid()).isEqualTo(playerUuid);
        assertThat(deserialized.activeChannel()).isEqualTo(ChatChannel.LOCAL);
        assertThat(deserialized.mentionSoundsEnabled()).isFalse();
        assertThat(deserialized.ignoredPlayers()).containsExactlyInAnyOrder(ignoredUuid1, ignoredUuid2);
    }

    @Test
    @DisplayName("Should add and remove ignored players correctly")
    void testIgnoreMutation() {
        UUID playerUuid = UUID.randomUUID();
        UUID targetUuid = UUID.randomUUID();

        ChatPreferences prefs = ChatPreferences.defaults(playerUuid);
        assertThat(prefs.isIgnored(targetUuid)).isFalse();

        ChatPreferences withIgnored = prefs.withIgnored(targetUuid);
        assertThat(withIgnored.isIgnored(targetUuid)).isTrue();

        ChatPreferences withoutIgnored = withIgnored.withoutIgnored(targetUuid);
        assertThat(withoutIgnored.isIgnored(targetUuid)).isFalse();
    }
}
