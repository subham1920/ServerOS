# Player Management Module Documentation

The **Player Management Module** (`net.serveros.modules.players`) provides a GUI-first player administration, moderation platform, profile and playtime tracking system, and core player utility suite for ServerOS.

---

## 1. Core Architecture & Subsystems

The module is decomposed into six dedicated subsystems:

1. **Staff Authority (`authority`)**:
   - `StaffAuthorityService`: Prevents lower-ranked staff from moderating equal or higher-ranked staff (`actorAuthority > targetAuthority`).
   - Hooks into LuckPerms group weights (`group.getWeight().orElse(0)`) or falls back to `serveros.authority.<N>` (OP = 1000, default = 0).
   - Console always operates with infinite authority (`Integer.MAX_VALUE`).

2. **Player Profiles (`profile`)**:
   - `PlayerProfile`: Immutable record tracking UUID, username, last IP, first seen, last seen, playtime accumulation, and persistent fly/god mode flags.
   - `PlayerProfileService`: Indexed username lookups for offline resolution with strict rejection of unknown non-UUID names.

3. **Punishments & Sanctions (`punishment`)**:
   - `PunishmentType`: Distinguishes between active restrictive sanctions (`BAN`, `TEMP_BAN`, `MUTE`, `TEMP_MUTE`, `FREEZE`) and instantaneous/historical events (`WARN`, `KICK`).
   - `PunishmentService`: Sequential per-target-UUID async mutation pipelines, active in-memory caches, and automatic non-retriggering warning threshold escalation.

4. **Freeze Subsystem (`freeze`)**:
   - `PlayerFreezeService` & `PlayerFreezeListener`: Intercepts `PlayerMoveEvent` to lock translational movement while allowing yaw/pitch head rotation.
   - Intercepts block breaking/placing, inventory clicking, item dropping, attacking, and command execution (allowing whitelisted commands like `/helpop`, `/msg`, `/r`).

5. **Player Utilities (`utility`)**:
   - `PlayerUtilityService`: Safe healing (health, hunger, saturation, negative potion debuff removal), feeding, persistent flight, persistent godmode, and 1..10 speed adjustment (`0.1f..1.0f`).

6. **GUI Platform (`gui`)**:
   - `PlayerListGui`: Paginated 54-slot player browser.
   - `PlayerProfileGui`: Centralized player diagnostic hub.
   - `PunishModalGui`, `ReasonSelectorGui`, `DurationSelectorGui`, `ConfirmActionGui`: Interactive moderation wizards.
   - `PunishmentHistoryGui`: Paginated historical audit log with right-click pardon/revoke capability.

---

## 2. Command Reference

| Command | Usage | Permission | Description |
|---|---|---|---|
| `/players` | `/players` | `serveros.players.list` | Opens the paginated Player Browser GUI. |
| `/player` | `/player [name]` | `serveros.players.use` | Opens player profile diagnostic GUI. |
| `/punish` | `/punish [name]` | `serveros.players.punish` | Opens interactive punishment wizard. |
| `/ban` | `/ban <player> [reason]` | `serveros.players.ban` | Permanently bans a player. |
| `/tempban` | `/tempban <player> <duration> [reason]` | `serveros.players.tempban` | Temporarily bans a player. |
| `/unban` | `/unban <player/uuid>` | `serveros.players.unban` | Pardons and unbans a player. |
| `/mute` | `/mute <player> [reason]` | `serveros.players.mute` | Permanently mutes a player. |
| `/tempmute` | `/tempmute <player> <duration> [reason]` | `serveros.players.tempmute` | Temporarily mutes a player. |
| `/unmute` | `/unmute <player>` | `serveros.players.unmute` | Unmutes a muted player. |
| `/kick` | `/kick <player> [reason]` | `serveros.players.kick` | Kicks an online player. |
| `/warn` | `/warn <player> [reason]` | `serveros.players.warn` | Issues an official warning. |
| `/warnings` | `/warnings [player]` | `serveros.players.warn` | Views warning history for player. |
| `/history` | `/history [player]` | `serveros.players.history` | Opens punishment history GUI. |
| `/freeze` | `/freeze <player>` | `serveros.players.freeze` | Freezes player in place. |
| `/unfreeze` | `/unfreeze <player>` | `serveros.players.freeze` | Unfreezes a frozen player. |
| `/heal` | `/heal [player]` | `serveros.players.heal` | Restores full health, food, and removes debuffs. |
| `/feed` | `/feed [player]` | `serveros.players.feed` | Restores hunger and saturation. |
| `/fly` | `/fly [player]` | `serveros.players.fly` | Toggles flight capability. |
| `/god` | `/god [player]` | `serveros.players.god` | Toggles complete invulnerability. |
| `/speed` | `/speed [walk\|fly] <1-10> [player]` | `serveros.players.speed` | Adjusts walking or flying speed (1..10). |

---

## 3. Configuration (`modules/player-management.yml`)

```yaml
player-management:
  warnings:
    auto-punish:
      enabled: true
      thresholds:
        3:
          action: "MUTE"
          duration: "1h"
          reason: "Exceeded 3 warning threshold"
        5:
          action: "BAN"
          duration: "1d"
          reason: "Exceeded 5 warning threshold"

  preset-reasons:
    - "Spamming in public chat"
    - "Harassment or inappropriate behavior"
    - "Cheating, X-Ray, or Unfair Advantage"
    - "Griefing or unauthorized modifications"
    - "Exploiting bugs or glitches"

  freeze:
    allow-head-rotation: true
    block-commands: true
    allowed-commands:
      - "/helpop"
      - "/msg"
      - "/r"
      - "/reply"
      - "/w"
      - "/tell"
```
