# ServerOS

> **Modern, Modular, All-in-One Minecraft Server QoL & Administration Operating System**

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-25-orange.svg)](https://openjdk.org/)
[![Paper](https://img.shields.io/badge/Paper-26.2-blue.svg)](https://papermc.io/)
[![Spigot](https://img.shields.io/badge/Spigot-26.2-yellow.svg)](https://www.spigotmc.org/)

---

## 🌟 Philosophy

ServerOS provides the full suite of functionality server owners would otherwise need 10–20 separate plugins to obtain, while remaining modular, configurable, performant, maintainable, and easy to operate.

---

## 🚀 Key Modules & Capabilities

- **Phase 0: Core Architecture**:
  - Modular DAG topological dependency sorter with error isolation.
  - Adventure 5 / MiniMessage formatting across all user-facing text.
  - Pluggable asynchronous storage abstraction (YAML, JSON).
  - Native LuckPerms 5.5 and Vault integrations.
  - Reusable exploit-proof GUI framework.
- **Phase 1: Homes Module**:
  - GUI-first paginated home manager (`/homes`).
  - Positional-only movement detection & multi-block collision safety validation.
  - Ordered per-player async mutation pipelines.
  - Granular limits (`serveros.homes.limit.<N>`, `serveros.homes.unlimited`).
- **Phase 2: TPA Module**:
  - Concurrency-safe atomic CAS state machine (`TpaRequest`).
  - GUI-first workflows (`TpaPlayerSelectionGui`, `TpaIncomingRequestsGui`, `TpaOutgoingRequestsGui`).
  - 1-second centralized expiration scheduler with audio/text notifications.
  - Persistent `/tptoggle` preferences with in-memory caching.
  - Warmup countdown with rotation-invariant positional movement cancellation.
- **Phase 3: Warps Module**:
  - GUI-first paginated warps browser (`/warps`, `/warp`).
  - Admin management modal (`WarpEditGui`) and deletion confirmation (`WarpConfirmDeleteGui`).
  - Access control modes (`PUBLIC`, `PERMISSION_RESTRICTED`, `ADMIN_ONLY`).
  - Authoritative world UUID identity with safe `WORLD_UNAVAILABLE` persistence and recovery.
  - Shared destination hazard checks and warmup countdown.
- **Phase 4: Player Management Module**:
  - GUI-first player administration hub (`PlayerListGui`, `PlayerProfileGui`).
  - Unified moderation wizard (`PunishModalGui`, `ReasonSelectorGui`, `DurationSelectorGui`, `ConfirmActionGui`).
  - Staff authority hierarchy (`StaffAuthorityService`) with LuckPerms group weights and numeric permissions.
  - Safe asynchronous pre-login ban enforcement with fail-open storage resilience.
  - Real-time player freeze system with head-look rotation preservation and interaction locks.
  - Core player utilities (`/heal`, `/feed`, `/fly`, `/god`, `/speed`).
  - Historical audit log browser (`PunishmentHistoryGui`) with right-click pardon/revocation.
  - Automatic non-retriggering warning threshold escalation.
- **Phase 5: Inventory Viewer & Offline Administration**:
  - GUI-first inventory inspection and real-time editing (`InventoryViewerGui`, `EnderChestViewerGui`, `InventoryPlayerSelectionGui`).
  - Online live main-thread bidirectional synchronization.
  - Conflict-safe slot-level queued offline modifications (`PendingInventoryUpdate`) validated on join.
  - Session token tracking (`SessionTokenService`) preventing race conditions during connection transitions.
  - Exploit-proof GUI click isolation with automated safe cursor item resolution on disconnect/close.
  - Comprehensive historical audit logging (`InventoryAuditService`).
- **Phase 6: Staff Mode Module**:
  - GUI-first administrative operating mode (`/staff`, `StaffModeGui`, `StaffSettingsGui`, `StaffTeleportGui`).
  - Atomic entry with pre-replacement snapshot persistence (`StorageService`: `data/staff-sessions/<uuid>.yml`).
  - Safe survival state preservation (main, armor, offhand NBT bytes, vitals, location, gamemode) with crash/disconnect auto-recovery.
  - Session-scoped PDC hotbar toolset (slots 0..8) with strict ownership and old-session invalidation.
  - Four-layer vanish engine with authority-based visibility hierarchy (`viewerAuthority >= vanishedPlayerAuthority`).
  - Paper 26.2 first-person spectator camera locking (`SpectateService`) with safe dismount and target disconnect protection.
  - Private staff communication channel (`/staffchat`, `/sc`) and event-driven subscription-filtered alert system.
- **Phase 7: Ranks & Permissions Module**:
  - Unified rank & permission platform bridging native ServerOS ranks with official LuckPerms 5.5 APIs.
  - Strict authoritative provider separation: LuckPerms mode (100% LuckPerms authoritative via `CachedPermissionData` and `CachedMetaData`) vs Internal standalone mode (100% ServerOS authoritative).
  - Provider-agnostic `EffectiveRank` domain abstraction for Chat, Tablist, and Scoreboard.
  - Deterministic 9-step internal permission evaluation engine with wildcard expansion and DAG cycle validation.
  - Min-heap scheduled one-shot timer + lazy expiration for temporary rank assignments.
  - Centralized server-side authority validation (`RankAuthorizationService`) enforcing $\text{actorAuthority} > \text{targetAuthority}$ and $\text{actorAuthority} > \text{rankWeight}$.
- **Phase 8: Tablist Module**:
  - High-performance, GUI-administered player list and tab formatting platform.
  - Native Paper 26.2 client-side tablist ordering via `player.setPlayerListOrder(int)` with 100% Scoreboard decoupling (zero scoreboard team pollution or collision).
  - Deterministic mathematical order calculation (`TablistOrderCalculator`) for rank weight descending, ascending, staff-first, and alphabetical modes.
  - Multi-line MiniMessage header and footer rendering with per-viewer dynamic placeholders (`<player>`, `<ping>`, `<world>`, `<online_players>`, `<visible_players>`, `<server_tps>`).
  - Strict Phase 6 Vanish integration ensuring vanished staff are completely hidden from ordinary players and accurately omitted from `<visible_players>` counts.
  - Staff indicator badges (`[STAFF]`) and vanity tags (`[V]`) visible only to authorized viewers.
  - 36-slot administrative configuration GUI (`TablistSettingsGui`) and `/tablist` management commands.
- **Phase 9: Scoreboard Module**:
  - Modern, GUI-administered sidebar scoreboard engine using native Paper 26.2 Adventure Component and `NumberFormat.blank()` APIs.
  - Stateful ownership lifecycle (`UNOWNED` $\to$ `ACTIVE` $\to$ `RESTORED`) with safe previous scoreboard instance restoration.
  - Configurable external plugin takeover policy (`YIELD`, `RECLAIM`, `IGNORE`).
  - Flicker-free differential line rendering skipping identical components in-place.
  - Deterministic 6-step template selection (`Permission` $\to$ `World` $\to$ `Priority` $\to$ `ID` $\to$ `Default`).
  - Multi-frame title animations, dynamic player vitals, coordinates, Vault economy balance (`<balance>`), rolling server TPS/MSPT, and $O(1)$ cached visibility counts.
  - Decoupled player toggle preferences (`ScoreboardPreferenceService`) persisted via `StorageService` without touching `PlayerProfile`.
  - 36-slot administrative configuration GUI (`ScoreboardSettingsGui`) and `/scoreboard` (`/sb`) command suite.
- **Phase 10: Chat Module**:
  - Modern, GUI-aware chat platform built on a deterministic `ChatPipeline` and native Paper 26.2 `AsyncChatEvent` + `ChatRenderer`.
  - Rich Adventure Component formatting with rank prefixes, suffixes, interactive hover stats, and click-to-message suggestions.
  - Punctuation-safe mention engine (`@Player`) with audio chimes, action bar notifications, and vanish privacy protection.
  - Strict MiniMessage tag sanitization and whitelisted color/formatting permissions preventing interactive exploit injection.
  - Anti-spam rate limiting, repeated message blocking, and configurable caps policy (`BLOCK`, `WARN`, `ALLOW`).
  - Proximity/local chat channels with squared-distance filtering and staff moderation spy (`[SPY]`).
  - Player ignore system (`/ignore`, `/unignore`, `/ignorelist`) with staff chat and broadcast immunity.
  - 36-slot administrative configuration GUI (`ChatSettingsGui`) and `/chat`, `/channel`, `/global`, `/local` commands.
- **Phase 11: Spawn Module**:
  - Enterprise-grade, GUI-first spawn management platform with discrete key storage (`global`, `first-join`, `world_<uuid>`, `group_<rankId>`).
  - Deterministic multi-tier routing resolution matrix (`Rank Group` $\to$ `World Spawn` $\to$ `Global Spawn` $\to$ `Vanilla Fallback`).
  - Strict Paper 26.2 `AsyncPlayerSpawnLocationEvent` first-join and forced-spawn positioning (zero teleports in `PlayerJoinEvent`).
  - Native `PlayerRespawnEvent` bed/anchor preservation with `PlayerPostRespawnEvent` lifecycle handling.
  - Interactive destination hazard classification (`WORLD_UNAVAILABLE`, `UNSAFE_LAVA`, `UNSAFE_FIRE`, `UNSAFE_SUFFOCATION`, `UNSAFE_VOID`).
  - 5-second warmup scheduler with rotation-invariant movement cancellation and damage cancellation.
  - Radius-based spawn protection against block breaking, block placing, PvP combat, and interaction.
  - Automatic void rescue engine with 3-second debounce cooldown.
  - 36-slot administrative management GUI (`SpawnSettingsGui`), 27-slot player info GUI (`SpawnInfoGui`), and `/spawn`, `/setspawn`, `/delspawn`, `/firstspawn` commands.
- **Phase 12: Player GUI Module**:
  - Unified, centralized, user-friendly player hub GUI platform ("ServerOS Player Hub") accessible via `/menu`, `/server`, `/servermenu`, `/playergui`, `/hub`.
  - Strict non-admin security boundary: guarantees zero leakage of moderation tools, ban/freeze/kick actions, staff mode toggles, or private IP addresses to ordinary players.
  - Zero schema duplication: stateless facade delegating preference mutations directly to `ScoreboardPreferenceService`, `TpaService`, and `ChatPreferencesService`.
  - Dynamic discovery and graceful degradation (`HIDE` or `GRAY_OUT` with audio/visual feedback) when optional modules are absent or disabled.
  - Rich 45-slot player hub (`PlayerHubGui`), 27-slot self profile inspection (`PlayerInfoGui`), 27-slot read-only rank inspection (`PlayerRankInfoGui`), 36-slot preference switcher (`PlayerPreferencesGui`), 27-slot server stats monitor (`ServerInfoGui`), and 27-slot TPA launcher (`TpaHubGui`).
  - Extensible section registry (`PlayerHubSectionRegistry`) for third-party plugins.
- **Phase 13: Server Utilities Module**:
  - Centralized administrative environment, lifecycle, communication, and diagnostics platform.
  - Environment controls: Presets (`DAY`, `NOON`, `AFTERNOON`, `SUNSET`, `NIGHT`, `MIDNIGHT`, `SUNRISE`), tick setting, and weather manipulation (`CLEAR`, `RAIN`, `STORM`) with duration support.
  - Typed GameRule engine: Interactive 45-slot paginated GUI for Paper 26.2 `GameRule<Boolean>` and `GameRule<Integer>` with zero deprecated string methods.
  - Asynchronous pre-login maintenance lockdown: Strict ban-first precedence hierarchy ($ \text{Ban} \to \text{Maintenance} \to \text{Login} $) and offline UUID permission evaluation.
  - Safe lifecycle countdown: Phased broadcasts, action-bar timers, world & player saving, and fallback to `Server#shutdown()`.
  - Tiered performance diagnostics: Separates lightweight 5-second metrics (TPS, MSPT, JVM RAM, CPU) from expensive 60-second world scans (loaded chunks, entity breakdowns).
  - Secure world inspector: Inspects environment metadata and dimensions while keeping generation seeds private without explicit permission.
  - 45-slot `/serverutils` central command hub and full `/time`, `/weather`, `/difficulty`, `/gamerule`, `/broadcast`, `/maintenance`, `/restartserver`, `/diagnostics`, `/worldinfo` command suite.

---

## 🛠️ Building from Source

```bash
# Requires JDK 25
./gradlew clean test check build
```

Built JAR will be located at `build/libs/ServerOS-<version>.jar`.

---

## 📜 License

ServerOS is licensed under the [MIT License](LICENSE).
