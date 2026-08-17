# ServerOS — Server Utilities Module Documentation

## Overview

The **Server Utilities Module** provides a comprehensive, centralized administrative toolset for managing server environments, global communication, server lifecycle and maintenance lockdown, and system diagnostics. It delivers modern Adventure MiniMessage formatting, typed Paper 26.2 `GameRule<T>` management, asynchronous pre-login maintenance enforcement, and tiered performance diagnostics caching without duplicating features from Player Management, Staff Mode, Spawn, or Player GUI.

---

## Key Features

1. **Environment Controls**:
   - **Time Manipulation**: Presets (`DAY`, `NOON`, `AFTERNOON`, `SUNSET`, `NIGHT`, `MIDNIGHT`, `SUNRISE`), arbitrary tick settings, and delta increments (`/day`, `/night`, `/time`).
   - **Weather Systems**: Clear/Sun, Rain, and Thunderstorm conditions with custom durations in seconds (`/sun`, `/rain`, `/storm`, `/weather`).
   - **Difficulty Configuration**: World-specific difficulty adjustment (`/difficulty`).
   - **Typed GameRule Engine**: Interactive 45-slot `GamerulesGui` supporting typed `GameRule<Boolean>` and `GameRule<Integer>` modification with zero deprecated string methods.

2. **Global Communication**:
   - **Sanitized Broadcasts**: Admin announcements (`/broadcast`, `/announce`, `/alert`) with Adventure MiniMessage formatting.
   - **Exploit Prevention**: Automatically strips dangerous interactive tags (`<click:run_command>`, `<insertion>`) unless the sender holds `serveros.utilities.broadcast.formatting.all`.
   - **Audio Alerts**: Dispatches customizable sound chimes (`BLOCK_NOTE_BLOCK_CHIME`) to online recipients.

3. **Lifecycle & Maintenance**:
   - **Lockdown Mode**: Intercepts connections asynchronously in `AsyncPlayerPreLoginEvent` with a customizable MiniMessage kick screen.
   - **Precedence Hierarchy**: Strictly enforces ban checks before maintenance checks ($ \text{Ban} \to \text{Maintenance} \to \text{Login} $). Banned players cannot bypass punishments via maintenance permissions.
   - **Safe Permission Lookup**: Queries `UUID` against LuckPerms cached data and operator lists during pre-login without requiring a `Player` entity.
   - **Lifecycle Scheduler**: Safe countdown scheduler (`/restartserver [delay]`, `/cancelrestart`) with action-bar countdowns, player and world data saving, and fallback to `Server#shutdown()`.

4. **Diagnostics & World Inspection**:
   - **Tiered Performance Caching**: Separates lightweight metrics (5-second throttle: TPS, MSPT, JVM RAM, CPU cores, active modules) from expensive scans (60-second throttle: loaded chunks, entity counts).
   - **Secure World Inspection**: `WorldInfoGui` and `/worldinfo` display world dimensions, bounds, and spawn coordinates while protecting world seeds from unauthorized viewers.

5. **Centralized Command Center**:
   - 45-slot `/serverutils` dashboard coordinating all utility menus.

---

## Commands & Permissions

| Command | Aliases | Permission | Description |
| :--- | :--- | :--- | :--- |
| `/serverutils` | `/utils`, `/sutils` | `serveros.utilities.use` | Opens the Server Utilities admin GUI hub. |
| `/time` | `/day`, `/night` | `serveros.utilities.time` | Sets or queries world time presets or ticks. |
| `/weather` | `/sun`, `/rain`, `/storm` | `serveros.utilities.weather` | Sets or queries world weather conditions. |
| `/difficulty` | `/diff` | `serveros.utilities.difficulty` | Sets or queries world difficulty mode. |
| `/gamerule` | `/gr` | `serveros.utilities.gamerule` | Modifies or inspects typed Bukkit/Paper gamerules. |
| `/broadcast` | `/announce`, `/alert`, `/bc` | `serveros.utilities.broadcast` | Broadcasts a formatted global announcement. |
| `/maintenance` | `/maint`, `/lockdown` | `serveros.utilities.maintenance` | Toggles or configures server maintenance mode. |
| `/restartserver` | `/serverrestart`, `/shutdownserver`, `/cancelrestart` | `serveros.utilities.restart` | Schedules or cancels server restart/shutdown. |
| `/diagnostics` | `/diag`, `/serverdiagnostics` | `serveros.utilities.diagnostics` | Views performance metrics and JVM runtime stats. |
| `/worldinfo` | `/winfo`, `/world` | `serveros.utilities.world` | Inspects detailed world environment metadata. |

---

## Configuration (`modules/server-utilities.yml`)

```yaml
server-utilities:
  enabled: true

  environment:
    default-weather-duration-seconds: 600
    notify-world-on-change: true

  broadcast:
    prefix: "<dark_gray>[<gradient:#ff512f:#dd2476><bold>ANNOUNCEMENT</bold></gradient>]</dark_gray> "
    sound: "BLOCK_NOTE_BLOCK_CHIME"
    play-sound: true

  maintenance:
    enabled: false
    kick-message: "<red><bold>Server Maintenance</bold></red>\n\n<gray>The server is currently undergoing scheduled maintenance.\nPlease check back later!</gray>\n\n<dark_gray>Reason: <white><reason></white></dark_gray>"
    default-reason: "Scheduled system upgrades"
    persist-across-restart: true

  lifecycle:
    default-restart-delay-seconds: 60
    countdown-broadcast-intervals: [300, 180, 120, 60, 30, 15, 10, 5, 4, 3, 2, 1]
    broadcast-prefix: "<dark_gray>[<gradient:#ff416c:#ff4b2b><bold>RESTART</bold></gradient>]</dark_gray> "
    sound: "BLOCK_NOTE_BLOCK_PLING"

  diagnostics:
    cheap-cache-seconds: 5
    expensive-cache-seconds: 60

  gui:
    hub-title: "<gradient:#00c6ff:#0072ff><bold>Server Utilities</bold></gradient>"
    sounds:
      click: "UI_BUTTON_CLICK"
      toggle: "BLOCK_NOTE_BLOCK_PLING"
      danger: "ENTITY_ENDERMAN_TELEPORT"
      back: "ITEM_ARMOR_EQUIP_GENERIC"
```
