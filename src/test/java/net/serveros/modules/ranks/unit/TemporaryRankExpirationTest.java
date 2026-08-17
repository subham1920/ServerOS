package net.serveros.modules.ranks.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.ranks.model.RankAssignment;
import net.serveros.modules.ranks.service.RankExpirationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TemporaryRankExpirationTest {

    @Test
    @DisplayName("Should process expirations when timestamp is reached")
    void testExpirationProcessing() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        RankExpirationService service = new RankExpirationService(plugin);

        List<UUID> expiredList = new ArrayList<>();
        service.setOnExpireCallback(expiredList::add);

        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();

        long past = System.currentTimeMillis() - 1000L;
        long future = System.currentTimeMillis() + 60_000L;

        RankAssignment exp1 = new RankAssignment(player1, "vip", past - 5000L, past, "CONSOLE", "Console");
        RankAssignment active2 = new RankAssignment(player2, "vip", past, future, "CONSOLE", "Console");

        service.registerAssignment(exp1);
        service.registerAssignment(active2);

        service.processExpirations();

        assertThat(expiredList).containsExactly(player1);
    }
}
