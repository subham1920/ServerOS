# ServerOS — Scoreboard Module

## 1. Overview
The **Scoreboard Module** (`net.serveros.modules.scoreboard`) provides a production-grade, highly configurable, GUI-first sidebar scoreboard system for Minecraft servers running Paper 26.2 (Java 25). It uses native Paper 26.2 Adventure Component APIs (`Objective.displayName(Component)`, `Score.customName(Component)`, and `Objective.numberFormat(NumberFormat.blank())`) to deliver flicker-free rendering, title animations, multi-template selection, dynamic placeholder resolution, Vault economy support, and vanish privacy protection.

---

## 2. Key Architecture & Features

### 2.1 Native Paper 26.2 Adventure API
- **Header Display**: Sets the objective title directly as an Adventure `Component` via `Objective.displayName(Component)`.
- **Score Custom Name**: Assigns line content directly via `Score.customName(Component)`.
- **Clean Sidebar (No Red Numbers)**: Uses `Objective.numberFormat(NumberFormat.blank())` to eliminate the score numbers (15..1) on the sidebar without legacy packet or color-code hacks.
- **Score Slots**: Uses fixed unique entry keys (`so_line_0` to `so_line_14`) with score values ($15$ down to $1$).

### 2.2 Scoreboard Ownership & Restoration Lifecycle
- **Stateful Lifecycle**:
  ```
  UNOWNED ──(acquire)──► ACQUIRING ──► ACTIVE ──(release)──► RELEASING ──► RESTORED
  ```
- **Session Preservation**: Before ServerOS takes ownership, the player's existing `Scoreboard` instance is captured in `ScoreboardSession`.
- **Safe Restoration**: When ServerOS disables or the player toggles off the sidebar, their previous scoreboard is safely restored.
- **Atomic Guards**: Protected against double acquisition and double release using atomic version tokens.

### 2.3 External Plugin Takeover Policy
Configurable via `modules/scoreboard.yml`:
- `YIELD` (Default): Yields control when an external plugin changes the player's scoreboard and cleanly releases the session.
- `RECLAIM`: Re-applies the owned ServerOS scoreboard on the next tick.
- `IGNORE`: Continues tracking internally without forcing player assignment.

### 2.4 Flicker-Free Differential Line Updates
- Compares `newComponent` with cached line `session.getLine(index)`.
- If identical, the update is skipped entirely.
- Title and lines are updated in-place without deleting/re-registering objectives or teams.

### 2.5 Deterministic 6-Step Template Selection
1. Ignore disabled templates.
2. Ignore templates whose `required-permission` check fails.
3. Ignore templates whose `world-restrictions` do not include the player's current world.
4. Sort candidates by `priority` descending.
5. Tie-break identical priorities alphabetically by `template.id()`.
6. Fall back to configured `default-template`.

### 2.6 Decoupled Player Preferences
- Player personal scoreboard toggle (`/sb toggle`) is persisted via `ScoreboardPreferenceService` backed by `StorageService.saveData("scoreboard-preferences", uuid, ...)`.
- `PlayerProfile` is completely untouched.

---

## 3. Placeholders

| Placeholder | Scope | Update Cadence | Description |
|---|---|---|---|
| `<player>` | Per-Player | Event / Static | Player username |
| `<display_name>` | Per-Player | Event / Static | Player display name |
| `<rank>` | Per-Player | Event / Static | Primary rank display name |
| `<rank_prefix>` | Per-Player | Event / Static | Primary rank prefix |
| `<rank_suffix>` | Per-Player | Event / Static | Primary rank suffix |
| `<rank_weight>` | Per-Player | Event / Static | Primary rank integer weight |
| `<ping>` | Per-Player | Periodic (5s / 100t) | Network latency in milliseconds |
| `<health>` | Per-Player | Event-driven / 1s | Current player health |
| `<max_health>` | Per-Player | Event-driven / 1s | Maximum player health |
| `<hunger>` | Per-Player | Event-driven / 1s | Food level (0..20) |
| `<world>` / `<world_name>`| Per-Player | Event-driven / 1s | Current world name |
| `<x>`, `<y>`, `<z>` | Per-Player | Periodic (1s / 20t) | Current block coordinates |
| `<balance>` | Per-Player | Periodic (10s / 200t)| Vault economy balance or "0.00" / "N/A" |
| `<staff>` | Per-Player | Event-driven / 1s | Staff badge (`<red>[STAFF]</red>`) or empty |
| `<vanished>` | Per-Player | Event-driven / 1s | Vanish badge (`<gray>[V]</gray>`) or empty |
| `<online_players>` | Global | Periodic (5s / 100t) | Total connected players count |
| `<visible_players>` | Per-Viewer | Periodic (5s / 100t) | Vanish-safe visible count ($O(1)$) |
| `<max_players>` | Global | Static | Server max player capacity |
| `<server_tps>` | Global | Periodic (1s / 20t) | 1-minute rolling average TPS |
| `<server_mspt>` | Global | Periodic (1s / 20t) | Server average tick time in ms |
| `<time>` | Global | Periodic (1s / 20t) | In-game world time (`HH:mm`) |
| `<date>` | Global | Periodic (5s / 100t) | Real-world date (`yyyy-MM-dd`) |

---

## 4. Configuration Reference (`modules/scoreboard.yml`)

```yaml
scoreboard:
  enabled: true

  ownership:
    mode: "serveros"
    restore-previous: true
    takeover-policy: "YIELD"

  default-template: "default"

  refresh:
    dynamic-ticks: 20
    ping-and-counts-ticks: 100
    balance-ticks: 200
    animation-ticks: 10

  templates:
    default:
      display-name: "Default Survival"
      enabled: true
      priority: 0
      title:
        - "<gradient:#00c6ff:#0072ff><bold>ServerOS Network</bold></gradient>"
      lines:
        - "<gray>Player: <white><player>"
        - "<gray>Rank: <rank_prefix><rank>"
        - "<gray>Balance: <gold>$<balance></gold>"
        - ""
        - "<gray>World: <white><world>"
        - "<gray>Coords: <white><x>, <y>, <z>"
        - ""
        - "<gray>Online: <green><visible_players></green><dark_gray>/</dark_gray><white><max_players></white>"
        - "<gray>Ping: <yellow><ping>ms</yellow> <dark_gray>•</dark_gray> TPS: <green><server_tps></green>"
        - ""
        - "<dark_gray>play.yourserver.net</dark_gray>"

    staff:
      display-name: "Staff Operating Mode"
      enabled: true
      required-permission: "serveros.scoreboard.template.staff"
      priority: 100
      title:
        - "<red><bold>STAFF MODE</bold></red>"
        - "<gold><bold>STAFF MODE</bold></gold>"
      lines:
        - "<gray>Staff: <white><player>"
        - "<gray>Rank: <rank_prefix><rank>"
        - "<gray>Vanish: <yellow><vanished></yellow>"
        - ""
        - "<gray>TPS: <green><server_tps></green> <dark_gray>•</dark_gray> MSPT: <yellow><server_mspt></yellow>"
        - "<gray>Online: <white><online_players> (<visible_players> vis)</white>"
        - "<gray>Coords: <white><world> (<x>,<y>,<z>)</white>"
        - ""
        - "<red>serveros.staff.mode</red>"
```

---

## 5. Commands & Permissions

### Commands
- `/scoreboard` or `/sb`: Opens the 36-slot `ScoreboardSettingsGui`.
- `/scoreboard toggle`: Toggles personal sidebar visibility on/off.
- `/scoreboard reload`: Hot-reloads `modules/scoreboard.yml` and refreshes all active sessions.
- `/scoreboard preview [template]`: Previews a specific template.
- `/scoreboard debug`: Dumps session lifecycle states, cached TPS, MSPT, and ownership mode.

### Permissions
- `serveros.scoreboard.use` (default: true)
- `serveros.scoreboard.toggle` (default: true)
- `serveros.scoreboard.admin` (default: op)
- `serveros.scoreboard.preview` (default: op)
- `serveros.scoreboard.template.staff` (default: op)
- `serveros.scoreboard.all` (default: op)
