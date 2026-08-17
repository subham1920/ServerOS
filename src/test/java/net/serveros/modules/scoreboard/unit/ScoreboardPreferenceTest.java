package net.serveros.modules.scoreboard.unit;

import net.serveros.core.storage.StorageService;
import net.serveros.modules.scoreboard.model.ScoreboardPreference;
import net.serveros.modules.scoreboard.service.ScoreboardPreferenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ScoreboardPreferenceTest {

    private StorageService storageService;
    private ScoreboardPreferenceService preferenceService;
    private UUID uuid;

    @BeforeEach
    void setUp() {
        this.storageService = Mockito.mock(StorageService.class);
        this.preferenceService = new ScoreboardPreferenceService(storageService);
        this.uuid = UUID.randomUUID();
    }

    @Test
    @DisplayName("Should load preferences from storage and update cache")
    void testLoadAndCache() {
        ScoreboardPreference pref = new ScoreboardPreference(uuid, false);
        when(storageService.loadData(eq("scoreboard-preferences"), eq(uuid.toString())))
                .thenReturn(CompletableFuture.completedFuture(Optional.of(pref.serialize())));

        ScoreboardPreference loaded = preferenceService.loadPreferences(uuid).join();

        assertThat(loaded.scoreboardEnabled()).isFalse();
        assertThat(preferenceService.isScoreboardEnabled(uuid)).isFalse();
    }

    @Test
    @DisplayName("Should save updated toggle preference to storage asynchronously")
    void testSaveToggle() {
        when(storageService.saveData(eq("scoreboard-preferences"), eq(uuid.toString()), any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        preferenceService.setScoreboardEnabled(uuid, false).join();

        assertThat(preferenceService.isScoreboardEnabled(uuid)).isFalse();
        verify(storageService).saveData(eq("scoreboard-preferences"), eq(uuid.toString()), any());
    }
}
