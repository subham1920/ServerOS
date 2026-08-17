package net.serveros.modules.scoreboard.unit;

import net.serveros.modules.scoreboard.model.ScoreboardConfig;
import net.serveros.modules.scoreboard.model.ScoreboardOwnershipMode;
import net.serveros.modules.scoreboard.model.ScoreboardTakeoverPolicy;
import net.serveros.modules.scoreboard.model.ScoreboardTemplate;
import net.serveros.modules.scoreboard.service.TemplateSelectionService;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class ScoreboardTemplateSelectionTest {

    private TemplateSelectionService service;
    private Player player;
    private World world;

    @BeforeEach
    void setUp() {
        this.service = new TemplateSelectionService();
        this.player = Mockito.mock(Player.class);
        this.world = Mockito.mock(World.class);
        when(player.isOnline()).thenReturn(true);
        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");
    }

    @Test
    @DisplayName("Should select template by highest priority and respect permissions")
    void testPriorityAndPermission() {
        ScoreboardTemplate defTpl = new ScoreboardTemplate("default", "Default", List.of("Default"), List.of(), true, 20, 10, List.of(), "", 0);
        ScoreboardTemplate staffTpl = new ScoreboardTemplate("staff", "Staff", List.of("Staff"), List.of(), true, 20, 10, List.of(), "serveros.staff", 100);

        Map<String, ScoreboardTemplate> templates = Map.of("default", defTpl, "staff", staffTpl);
        ScoreboardConfig config = new ScoreboardConfig(true, ScoreboardOwnershipMode.SERVEROS, true, ScoreboardTakeoverPolicy.YIELD, "default", 20, 100, 200, 10, templates);

        // Player without permission gets default
        when(player.hasPermission("serveros.staff")).thenReturn(false);
        ScoreboardTemplate selected1 = service.selectTemplate(player, config);
        assertThat(selected1.id()).isEqualTo("default");

        // Player with permission gets staff
        when(player.hasPermission("serveros.staff")).thenReturn(true);
        ScoreboardTemplate selected2 = service.selectTemplate(player, config);
        assertThat(selected2.id()).isEqualTo("staff");
    }

    @Test
    @DisplayName("Should respect world restrictions")
    void testWorldRestrictions() {
        ScoreboardTemplate defTpl = new ScoreboardTemplate("default", "Default", List.of("Default"), List.of(), true, 20, 10, List.of(), "", 0);
        ScoreboardTemplate netherTpl = new ScoreboardTemplate("nether", "Nether", List.of("Nether"), List.of(), true, 20, 10, List.of("world_nether"), "", 50);

        Map<String, ScoreboardTemplate> templates = Map.of("default", defTpl, "nether", netherTpl);
        ScoreboardConfig config = new ScoreboardConfig(true, ScoreboardOwnershipMode.SERVEROS, true, ScoreboardTakeoverPolicy.YIELD, "default", 20, 100, 200, 10, templates);

        when(world.getName()).thenReturn("world_nether");
        ScoreboardTemplate selected = service.selectTemplate(player, config);
        assertThat(selected.id()).isEqualTo("nether");
    }

    @Test
    @DisplayName("Should tie-break identical priority templates alphabetically by ID")
    void testAlphabeticalTieBreaking() {
        ScoreboardTemplate tplB = new ScoreboardTemplate("beta", "Beta", List.of("B"), List.of(), true, 20, 10, List.of(), "", 10);
        ScoreboardTemplate tplA = new ScoreboardTemplate("alpha", "Alpha", List.of("A"), List.of(), true, 20, 10, List.of(), "", 10);

        Map<String, ScoreboardTemplate> templates = new LinkedHashMap<>();
        templates.put("beta", tplB);
        templates.put("alpha", tplA);

        ScoreboardConfig config = new ScoreboardConfig(true, ScoreboardOwnershipMode.SERVEROS, true, ScoreboardTakeoverPolicy.YIELD, "default", 20, 100, 200, 10, templates);

        ScoreboardTemplate selected = service.selectTemplate(player, config);
        assertThat(selected.id()).isEqualTo("alpha");
    }
}
