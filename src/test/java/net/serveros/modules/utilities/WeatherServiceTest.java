package net.serveros.modules.utilities;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.utilities.service.WeatherService;
import org.bukkit.Server;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.*;

class WeatherServiceTest {

    private ServerOSPlugin plugin;
    private Server server;
    private World world;
    private WeatherService weatherService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        world = mock(World.class);

        when(plugin.getServer()).thenReturn(server);
        when(server.isPrimaryThread()).thenReturn(true);

        weatherService = new WeatherService(plugin);
    }

    @Test
    @DisplayName("Should parse weather types")
    void testWeatherTypes() {
        assertEquals(WeatherService.WeatherType.CLEAR, WeatherService.WeatherType.fromString("clear"));
        assertEquals(WeatherService.WeatherType.CLEAR, WeatherService.WeatherType.fromString("sun"));
        assertEquals(WeatherService.WeatherType.RAIN, WeatherService.WeatherType.fromString("rain"));
        assertEquals(WeatherService.WeatherType.STORM, WeatherService.WeatherType.fromString("storm"));
        assertNull(WeatherService.WeatherType.fromString("tornado"));
    }

    @Test
    @DisplayName("Should apply clear weather")
    void testSetClear() {
        weatherService.setWeather(world, WeatherService.WeatherType.CLEAR, 300);
        verify(world).setStorm(false);
        verify(world).setThundering(false);
        verify(world).setClearWeatherDuration(6000);
    }

    @Test
    @DisplayName("Should apply rain")
    void testSetRain() {
        weatherService.setWeather(world, WeatherService.WeatherType.RAIN, 300);
        verify(world).setStorm(true);
        verify(world).setThundering(false);
        verify(world).setWeatherDuration(6000);
    }

    @Test
    @DisplayName("Should apply storm")
    void testSetStorm() {
        weatherService.setWeather(world, WeatherService.WeatherType.STORM, 300);
        verify(world).setStorm(true);
        verify(world).setThundering(true);
        verify(world).setWeatherDuration(6000);
        verify(world).setThunderDuration(6000);
    }
}
