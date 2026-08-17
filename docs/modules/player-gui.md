# Player GUI Module (ServerOS Player Hub)

## 1. Overview & Purpose

The **Player GUI Module** serves as the unified, centralized, and user-friendly interface layer ("ServerOS Player Hub") designed specifically for ordinary players. It bridges disparate gameplay features—including **Homes**, **Warps**, **Spawn**, **TPA**, **Chat Preferences**, **Rank Information**, **Scoreboard Toggles**, and **Server Overview**—into a cohesive, GUI-first player experience accessible via `/menu` (and aliases `/server`, `/servermenu`, `/playergui`, `/hub`).

### Strict Architectural Boundaries

- **Player Hub vs. Admin Management**: The Player GUI module is **strictly self-facing and player-oriented**. It NEVER exposes administrative moderation controls, ban/freeze/kick tools, staff mode toggles, or offline inventory edit controls.
- **Zero Schema Duplication**: The module is completely stateless regarding persistent data. Preference modifications made in the Player GUI are delegated directly to the authoritative domain modules (`ScoreboardPreferenceService`, `TpaService`, `ChatPreferencesService`).
- **Graceful Degradation**: Optional module dependencies (Homes, Warps, Spawn, TPA, Chat, Ranks, Scoreboard) are discovered dynamically. If a module is absent or disabled, the hub seamlessly adjusts (either hiding buttons or graying them out with descriptive tooltip indicators) without errors.

---

## 2. Core Components & GUIs

### 2.1 Main Player Hub (`PlayerHubGui`)
- **Layout**: 45-slot paginated inventory GUI (configurable 3 to 6 rows).
- **Header (Slot 4)**: Live player profile head showing online ping, current world, Vault economy balance, effective rank, and total playtime.
- **Feature Categories**:
  - **Slot 10**: My Homes (displays saved count and maximum limit; routes to `HomesGui`).
  - **Slot 12**: Server Warps (displays accessible count; routes to `/warps`).
  - **Slot 14**: Server Spawn (Left-click: teleports to spawn; Right-click: opens `SpawnInfoGui`).
  - **Slot 16**: Teleport Requests / TPA (displays pending incoming/outgoing count; routes to `TpaHubGui`).
  - **Slot 20**: My Profile (routes to `PlayerInfoGui`).
  - **Slot 22**: Rank & Permissions (routes to `PlayerRankInfoGui`).
  - **Slot 24**: Chat Settings (routes to `ChatSettingsGui`).
  - **Slot 29**: Player Preferences (routes to `PlayerPreferencesGui`).
  - **Slot 33**: Server Information (routes to `ServerInfoGui`).
  - **Slot 40**: Close Button (centered on bottom row).
- **Extensible Registry**: Third-party plugins and ServerOS extensions can register custom sections dynamically via `PlayerHubSectionRegistry`.

### 2.2 Player Profile Info GUI (`PlayerInfoGui`)
- **Layout**: 27-slot self-facing statistics window.
- **Displayed Vitals**: Health, hunger, gamemode, flying status, coordinates, ping, total playtime, and first-joined timestamp.
- **Privacy Guard**: Strictly omits player IP addresses, staff status, vanished flags, and punishment logs.

### 2.3 Rank Information GUI (`PlayerRankInfoGui`)
- **Layout**: 27-slot read-only rank inspection window.
- **Displayed Attributes**: Primary group ID, display name, formatted prefix/suffix, numeric weight/priority, and temporary rank countdown/expiration.
- **Immutability Guard**: Strictly read-only; ordinary players cannot modify permissions or rank assignments.

### 2.4 Player Preferences GUI (`PlayerPreferencesGui`)
- **Layout**: 36-slot toggle dashboard.
- **Interactive Toggles**:
  - **Scoreboard Visibility**: Toggles sidebar scoreboard on/off (persisted in `ScoreboardPreferenceService`).
  - **TPA Request Acceptance**: Toggles incoming teleport requests (persisted in `TpaService`).
  - **Chat Mention Audio Chimes**: Toggles ping sounds when mentioned in chat (persisted in `ChatPreferencesService`).
  - **Active Chat Channel**: Cycles active outgoing chat between Global and Local channels.

### 2.5 Server Information GUI (`ServerInfoGui`)
- **Layout**: 27-slot public server dashboard.
- **Reported Metrics**: Server software version (Paper 26.2), ServerOS version, current TPS, JVM memory allocation, online player count, loaded world count, and active ServerOS module count.

### 2.6 TPA Request Hub (`TpaHubGui`)
- **Layout**: 27-slot teleport management window.
- **Actions**: Send TPA (`/tpa`), Send TPA-Here (`/tpahere`), View/Accept/Deny Incoming Requests, View/Cancel Outgoing Requests.

---

## 3. Configuration Specification (`modules/player-gui.yml`)

```yaml
# ==============================================================================
# ServerOS — Player GUI Module Configuration
# ==============================================================================

player-gui:
  # Title displayed in the main player menu
  hub-title: "<gradient:#00c6ff:#0072ff><bold>ServerOS Player Hub</bold></gradient>"
  
  # Number of rows for the main hub menu (3 - 6)
  hub-rows: 5

  # Behavior when an optional module is disabled or player lacks permission:
  # - HIDE: Item slot is left empty / filled with background pane
  # - GRAY_OUT: Item is replaced with a structure void and strikethrough label
  disabled-feature-behavior: GRAY_OUT

  # Sub-GUI Window Titles
  titles:
    profile: "<gold><bold>My Profile & Vitals</bold></gold>"
    rank-info: "<aqua><bold>Rank & Permission Details</bold></aqua>"
    preferences: "<light_purple><bold>Player Preferences</bold></light_purple>"
    server-info: "<green><bold>Server Information</bold></green>"
    tpa-hub: "<dark_purple><bold>Teleport Requests (TPA)</bold></dark_purple>"

  # Audio Feedback (Paper Sound enum constants)
  sounds:
    open-menu: "BLOCK_NOTE_BLOCK_PLING"
    click-button: "UI_BUTTON_CLICK"
    disabled-action: "ENTITY_VILLAGER_NO"
    toggle-preference: "UI_BUTTON_CLICK"
    navigate-back: "ITEM_ARMOR_EQUIP_GENERIC"
```

---

## 4. Commands & Permissions

| Command | Aliases | Description | Permission | Default |
| :--- | :--- | :--- | :--- | :--- |
| `/menu` | `/server`, `/servermenu`, `/playergui`, `/hub` | Opens the ServerOS Player Hub GUI. | `serveros.playergui.use` | `true` |
| `/menu debug` | — | Displays active module states and registered sections. | `serveros.playergui.admin` | `op` |
| `/menu reload` | — | Reloads `modules/player-gui.yml` from disk. | `serveros.playergui.admin` | `op` |
