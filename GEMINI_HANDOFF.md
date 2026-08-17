# ServerOS — Complete Project Technical Handoff & Architecture Reference

> **Generated**: 2026-08-17  
> **Status**: Completed through **Phase 10 (Chat Module)**  
> **Automated Tests**: **265 / 265 Passing** (100% Success Rate)  
> **Repository**: [subham1920/ServerOS](https://github.com/subham1920/ServerOS)  
> **Target Environment**: Paper 26.2 (Java 25) • Minecraft 1.21.x  

---

## 1. Project Identity

| Property | Value |
|---|---|
| **Project Name** | ServerOS |
| **Plugin Name** | `ServerOS` |
| **Base Namespace** | `net.serveros` |
| **Project Purpose** | Production-grade, all-in-one modular server administration and quality-of-life platform for Minecraft servers, replacing 10+ disjoint legacy plugins with a unified, GUI-first modular monolith. |
| **Minecraft Target** | 1.21.x / 1.21.4+ |
| **Paper API Target** | Paper 26.2 (`io.papermc.paper:paper-api:26.2.build.112-stable`) |
| **Spigot Target** | Spigot 26.2 compatibility maintained through standard Paper public API |
| **Java Version** | Java 25 (`JavaLanguageVersion.of(25)`) with preview/compiler args `-Xlint:all,-processing` |
| **Gradle Version** | Gradle 9.6.1 (Wrapper) |
| **Gradle DSL** | Kotlin DSL (`build.gradle.kts`, `settings.gradle.kts`) |
| **Text Component Engine** | Kyori Adventure 4.x & MiniMessage (Paper native) |
| **License** | MIT License (`LICENSE`) |
| **Repository Visibility** | Public GitHub repository |
| **Intended Distribution** | Modrinth & GitHub Releases |
| **Metrics** | bStats 3.2.1 shaded & relocated to `net.serveros.libs.bstats` (configurable opt-out) |

---

## 2. Master Product Vision

ServerOS is an **all-in-one modular monolith**. Instead of deploying 10+ disparate plugins with clashing scoreboard engines, conflicting tablist teams, inconsistent chat formatters, and fragmented SQLite databases, ServerOS provides a single, high-performance JAR containing decoupled, independently toggleable feature modules.

### Core Tenets:
1. **Modular Monolith**: One JAR. Modules extend `AbstractModule` and communicate via public service interfaces.
2. **GUI-First Workflows**: Every administrative and player capability has an interactive, exploit-proof chest GUI.
3. **LuckPerms-First, Standalone-Capable**: Seamlessly delegates permissions and ranks to LuckPerms 5.5 when present, but provides a 100% functional internal DAG permission engine when running standalone.
4. **Paper 26.2 Public APIs Only**: Zero NMS/internal CraftBukkit dependencies. Utilizes modern Paper APIs (`player.setPlayerListOrder(int)`, `AsyncChatEvent`, `ChatRenderer`, `NumberFormat.blank()`).
5. **Strict Exploitation & Duplication Immunity**: Atomic storage transactions, PDC session validation, inventory snapshots, and drag/click cancellation across all menus.

### Original Roadmap & Module Status

| Phase | Module Name | Scope & Purpose | Status |
|---|---|---|---|
| **Phase 0** | **Core Architecture** | Module lifecycle, StorageService, ConfigurationService, MessageService, GUI framework, Teleport safety, Commands | **COMPLETE** |
| **Phase 1** | **Homes** | Multi-home management, GUI browser, world UUID validation, VIP numeric limits, teleport safety | **COMPLETE** |
| **Phase 2** | **TPA** | TPA & TPA-Here request lifecycle, state machine, timeout scheduler, toggle preferences, GUI | **COMPLETE** |
| **Phase 3** | **Warps** | Server warp points, category/icon customization, permission-gated warps, GUI browser, safety checks | **COMPLETE** |
| **Phase 4** | **Player Management** | Moderation suite (Ban, TempBan, Mute, TempMute, Warn, Kick, Freeze), player profiles, staff authority | **COMPLETE** |
| **Phase 5** | **Inventory Viewer** | Live online inventory viewing/editing, offline inventory persistence, snapshot rollback, cursor safety | **COMPLETE** |
| **Phase 6** | **Staff Mode** | Atomic staff mode toggle, PDC session-bound hotbar tools, multi-tier vanish, spectate, crash recovery | **COMPLETE** |
| **Phase 7** | **Ranks & Permissions** | Dual-mode ranks (Internal DAG engine vs LuckPerms 5.5 integration), GUI rank editor, audit logger | **COMPLETE** |
| **Phase 8** | **Tablist** | Player list headers/footers, sorting via `player.setPlayerListOrder(int)`, vanish isolation, zero scoreboard coupling | **COMPLETE** |
| **Phase 9** | **Scoreboard** | Flicker-free sidebar scoreboards, `NumberFormat.blank()`, per-player ownership lifecycle, dynamic placeholders, animations | **COMPLETE** |
| **Phase 10** | **Chat** | Deterministic `ChatPipeline`, Adventure `ChatRenderer`, mentions (`@Player`), anti-spam, proximity channels, ignore system | **COMPLETE** |
| **Phase 11** | **Spawn Module** | World spawn points, first-join spawn, per-group/rank spawns, respawn priority, void-fall protection, GUI | **NEXT / PLANNED** |
| **Phase 12** | **Player GUI Modules** | Interactive Kit system, server rules modal, interactive `/help` menu, custom chest menu creator | **PLANNED** |
| **Phase 13** | **Server Utilities** | Scheduled auto-announcements, maintenance mode, Discord webhooks, server vitals crash recovery, TPS alerts | **PLANNED** |
| **Phase 14** | **Final Hardening & Release** | Performance benchmarks, final integration validation, release build packaging for Modrinth & GitHub | **PLANNED** |

---

## 3. Completed Phases & Git History

```
* 6701d99 (HEAD -> main, origin/main, feature/chat) feat(chat): Phase 10 — Chat Module
* 782d72c (origin/feature/scoreboard, feature/scoreboard) feat(scoreboard): Phase 9 — Scoreboard Module
* 75118e7 (origin/feature/tablist, feature/tablist) chore: expand .gitignore for GitHub push
* a12b46b feat(tablist): Phase 8 — Tablist Module
* 092661d (origin/feature/ranks, feature/ranks) feat(ranks): add GUI-first rank and permission management
* 8b083a6 (origin/feature/staff, feature/staff) feat(staff): add GUI-first staff mode
* df0daa5 (origin/feature/inventory, feature/inventory) feat(inventory): add GUI-first inventory viewer and offline administration
* d69ce70 (origin/feature/player-management, feature/player-management) feat(players): add GUI-first player management and moderation platform
* df55964 (origin/feature/warps, feature/warps) feat(warps): add GUI-first warp management
* 83d7084 (origin/feature/tpa, feature/tpa) feat(tpa): add GUI-first teleport requests
* 924a699 (origin/feature/homes, feature/homes) feat(homes): add GUI-first home management
* 01e2867 (origin/feature/core, feature/core) feat(core): establish ServerOS core architecture
* 577e0e6 chore: initialize ServerOS repository
```

### Completed Phase Breakdown

| Phase | Branch | Commit | Key Features Delivered | Tests |
|---|---|---|---|---|
| **Phase 0: Core** | `feature/core` | `01e2867` | Core module manager, StorageService (YAML/JSON), ConfigurationService, MessageService, Gui framework, Command framework, LocationService, CooldownService, TeleportSafetyStatus. | 11 |
| **Phase 1: Homes** | `feature/homes` | `924a699` | Multi-home engine, permission-based numeric limits, `HomesGui` (54-slot), name regex validation, world UUID resolution, safe teleport arrival. | 22 |
| **Phase 2: TPA** | `feature/tpa` | `83d7084` | Non-blocking TPA/TPA-Here state machine (`PENDING` $\to$ `ACCEPTED`/`DENIED`/`EXPIRED`/`CANCELLED`), concurrent latch safety, `/tpatoggle` persistence, `TpaGui`. | 26 |
| **Phase 3: Warps** | `feature/warps` | `df55964` | Global warp manager, category/icon customization, `/warps` 54-slot GUI, safe location classification, permission limits. | 32 |
| **Phase 4: Players** | `feature/player-management` | `d69ce70` | Moderation engine (`BAN`, `TEMPBAN`, `MUTE`, `TEMPMUTE`, `WARN`, `KICK`, `FREEZE`), `StaffAuthorityService`, `PlayerProfileGui`, `PunishmentHistoryGui`. | 39 |
| **Phase 5: Inventory** | `feature/inventory` | `df0daa5` | Online live viewer, offline player inventory management with async disk synchronization, session tokens, audit logging, `OfflineInventoryGui`. | 26 |
| **Phase 6: Staff** | `feature/staff` | `8b083a6` | Atomic Staff Mode entry/exit, 9 session-bound PDC tools, multi-tier vanish hierarchy (`serveros.staff.vanish.see`), spectate subsystem, crash recovery. | 29 |
| **Phase 7: Ranks** | `feature/ranks` | `092661d` | Dual-mode authorization (`InternalRankProvider` with DAG inheritance and cycle detection vs `LuckPermsRankProvider` 5.5 API), `RanksGui`, `RankEditorGui`. | 21 |
| **Phase 8: Tablist** | `feature/tablist` | `a12b46b` | Native Paper `player.setPlayerListOrder(int)` client-side sorting (100% Scoreboard decoupled), header/footer formatting, vanish privacy filter, `TablistSettingsGui`. | 21 |
| **Phase 9: Scoreboard** | `feature/scoreboard` | `782d72c` | Flicker-free sidebar scoreboards, Paper 26.2 `NumberFormat.blank()` (no red numbers), stateful session lifecycle (`UNOWNED` $\to$ `ACTIVE` $\to$ `RESTORED`), takeover policy (`YIELD`), `ScoreboardSettingsGui`. | 22 |
| **Phase 10: Chat** | `feature/chat` | `6701d99` | Deterministic `ChatPipeline`, Adventure `ChatRenderer` (signed chat preserved), `@Player` punctuation mentions, anti-spam, proximity channels, ignore list, `ChatSettingsGui`. | 16 |
| **Total** | | | **All 11 Modules Integrated & Functional** | **265** |

---

## 4. Current Test & Build Verification

Verification command executed on JDK 25:
```bash
./gradlew clean test check build
```

- **Total Unit & Integration Tests**: **265**
- **Passed**: **265**
- **Failed**: **0**
- **Skipped**: **0**
- **Build Status**: `BUILD SUCCESSFUL` (in 35s)
- **Check Status**: Clean static checks; zero checkstyle/spotless failures.
- **Git Whitespace Status**: `git diff --check` returns 0 warnings/errors.

---

## 5. Complete File Structure

```
ServerOS/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
├── README.md
├── LICENSE
├── CHANGELOG.md
├── CONTRIBUTING.md
├── structure.txt
├── progress.txt
├── report.txt
├── GEMINI_HANDOFF.md
├── GEMINI_CONTEXT_SHORT.md
├── docs/
│   ├── architecture/
│   │   └── core-architecture.md
│   ├── configuration/
│   │   └── configuration-guide.md
│   ├── commands/
│   │   └── command-reference.md
│   ├── permissions/
│   │   └── permission-reference.md
│   ├── modules/
│   │   ├── module-lifecycle.md
│   │   ├── homes.md
│   │   ├── tpa.md
│   │   ├── warps.md
│   │   ├── player-management.md
│   │   ├── inventory.md
│   │   ├── staff.md
│   │   ├── ranks.md
│   │   ├── tablist.md
│   │   ├── scoreboard.md
│   │   └── chat.md
│   ├── integrations/
│   │   └── vault-and-luckperms.md
│   └── development/
│       └── developer-guide.md
├── src/
│   ├── main/
│   │   ├── java/net/serveros/
│   │   │   ├── ServerOSPlugin.java
│   │   │   ├── api/
│   │   │   │   ├── ServerOSAPI.java
│   │   │   │   └── module/
│   │   │   │       ├── AbstractModule.java
│   │   │   │       ├── ModuleMetadata.java
│   │   │   │       ├── ModuleState.java
│   │   │   │       └── ServerOSModule.java
│   │   │   ├── core/
│   │   │   │   ├── command/
│   │   │   │   │   ├── CommandContext.java
│   │   │   │   │   ├── CommandService.java
│   │   │   │   │   ├── ServerOSCommand.java
│   │   │   │   │   └── ServerOSMasterCommand.java
│   │   │   │   ├── config/
│   │   │   │   │   ├── ConfigFile.java
│   │   │   │   │   └── ConfigurationService.java
│   │   │   │   ├── cooldown/
│   │   │   │   │   └── CooldownService.java
│   │   │   │   ├── gui/
│   │   │   │   │   ├── Gui.java
│   │   │   │   │   ├── GuiButton.java
│   │   │   │   │   ├── GuiContext.java
│   │   │   │   │   ├── GuiListener.java
│   │   │   │   │   └── GuiService.java
│   │   │   │   ├── integration/
│   │   │   │   │   ├── IntegrationService.java
│   │   │   │   │   ├── LuckPermsIntegration.java
│   │   │   │   │   └── VaultIntegration.java
│   │   │   │   ├── location/
│   │   │   │   │   ├── LocationService.java
│   │   │   │   │   └── TeleportSafetyStatus.java
│   │   │   │   ├── logging/
│   │   │   │   │   └── ServerOSLogger.java
│   │   │   │   ├── message/
│   │   │   │   │   ├── MessageKey.java
│   │   │   │   │   ├── MessageService.java
│   │   │   │   │   └── PlaceholderRegistry.java
│   │   │   │   ├── metrics/
│   │   │   │   │   └── MetricsService.java
│   │   │   │   ├── module/
│   │   │   │   │   └── ModuleManager.java
│   │   │   │   ├── permission/
│   │   │   │   │   ├── InternalPermissionProvider.java
│   │   │   │   │   ├── LuckPermsPermissionProvider.java
│   │   │   │   │   ├── PermissionProvider.java
│   │   │   │   │   └── PermissionService.java
│   │   │   │   ├── storage/
│   │   │   │   │   ├── JsonStorageProvider.java
│   │   │   │   │   ├── StorageProvider.java
│   │   │   │   │   ├── StorageService.java
│   │   │   │   │   └── YamlStorageProvider.java
│   │   │   │   └── util/
│   │   │   │       ├── TextUtils.java
│   │   │   │       └── ValidationUtils.java
│   │   │   └── modules/
│   │   │       ├── homes/ (HomeModule, model, service, gui, command, listener)
│   │   │       ├── tpa/ (TpaModule, model, service, gui, command, listener)
│   │   │       ├── warps/ (WarpsModule, model, service, gui, command, listener)
│   │   │       ├── players/ (PlayerManagementModule, profile, punishment, freeze, gui, command, listener)
│   │   │       ├── inventory/ (InventoryModule, model, service, gui, command, listener)
│   │   │       ├── staff/ (StaffModule, model, service, tool, vanish, spectate, gui, command, listener)
│   │   │       ├── ranks/ (RanksModule, model, provider, service, gui, command, listener)
│   │   │       ├── tablist/ (TablistModule, model, adapter, service, gui, command, listener)
│   │   │       ├── scoreboard/ (ScoreboardModule, model, adapter, service, gui, command, listener)
│   │   │       └── chat/ (ChatModule, model, service, gui, command, listener)
│   │   └── resources/
│   │       ├── plugin.yml
│   │       ├── config.yml
│   │       ├── modules.yml
│   │       ├── messages.yml
│   │       └── modules/
│   │           ├── homes.yml
│   │           ├── tpa.yml
│   │           ├── warps.yml
│   │           ├── players.yml
│   │           ├── inventory.yml
│   │           ├── staff.yml
│   │           ├── ranks.yml
│   │           ├── tablist.yml
│   │           ├── scoreboard.yml
│   │           └── chat.yml
│   └── test/java/net/serveros/
│       ├── config/ConfigurationServiceTest.java
│       ├── cooldown/CooldownServiceTest.java
│       ├── message/MessageServiceTest.java
│       ├── module/ModuleManagerTest.java
│       ├── permission/PermissionServiceTest.java
│       ├── storage/ (JsonStorageProviderTest, YamlStorageProviderTest)
│       ├── util/ (TextUtilsTest, ValidationUtilsTest)
│       └── modules/
│           ├── homes/ (7 test suites)
│           ├── tpa/ (7 test suites)
│           ├── warps/ (8 test suites)
│           ├── players/ (9 test suites)
│           ├── inventory/ (12 test suites)
│           ├── staff/ (15 test suites)
│           ├── ranks/ (14 test suites)
│           ├── tablist/ (10 test suites)
│           ├── scoreboard/ (15 test suites)
│           └── chat/ (16 test suites)
```

---

## 6. Core Architecture & Services

The ServerOS core (`net.serveros.core`) provides unified shared services consumed by all modules:

### 6.1 Module Management (`ModuleManager`, `AbstractModule`)
- Discovers modules during plugin startup.
- Resolves module dependencies (`ModuleMetadata.dependencies()`, `softDependencies()`).
- Tracks lifecycle states (`UNLOADED`, `LOADED`, `ENABLED`, `DISABLED`, `FAILED`).
- Provides error isolation: a failure in one module never crashes the server or disables unrelated modules.

### 6.2 Configuration System (`ConfigurationService`, `ConfigFile`)
- Thread-safe read/write lock around YAML configurations.
- Automatic resource extraction with fallback defaults.
- Atomic saves via temporary files (`.tmp` $\to$ atomic move).
- Hot-reload support via `/serveros reload`.

### 6.3 Messaging Engine (`MessageService`, `PlaceholderRegistry`)
- Kyori Adventure MiniMessage rendering for all messages and system components.
- Centralized message keys (`messages.yml`).
- Prefix support (`<prefix>` tags).
- TagResolver placeholder injection with positional and named tags.

### 6.4 Storage Layer (`StorageService`, `StorageProvider`)
- Category-based asynchronous persistence (`data/<category>/<key>.yml` or `.json`).
- Thread model: all disk I/O runs asynchronously on background thread pools; returns `CompletableFuture<T>`.
- Path traversal prevention via `ValidationUtils.isSafeStorageKey(key)` blocking `..`, `/`, `\`.
- Current Implementations: `YamlStorageProvider` (default), `JsonStorageProvider`.
- Planned: SQLite, MySQL, MariaDB via JDBC.

### 6.5 Permission System (`PermissionService`)
- Dual-provider model: `LuckPermsPermissionProvider` vs `InternalPermissionProvider`.
- Automatically hooks LuckPerms 5.5 when enabled on the server.
- Fallback internal permission check directly querying Bukkit `Permissible`.

### 6.6 GUI Framework (`GuiService`, `Gui`, `GuiButton`, `GuiContext`)
- Standardized 9..54 slot chest inventory abstraction.
- Built-in event cancellation: blocks inventory dragging, shift-clicking, number-key hotbar swapping, and offhand swapping.
- Cursor item protection: safe inventory close handling.
- Automatic listener registration and lifecycle cleanup.

### 6.7 Command Framework (`CommandService`, `ServerOSCommand`, `CommandContext`)
- Dynamic Bukkit command registration without manual `plugin.yml` registration required at runtime.
- Automatic permission checking and customizable no-permission messages.
- Cooldown integration via `CooldownService`.
- Subcommand tree routing with integrated tab-completion filtering.

### 6.8 Teleport & Location Engine (`LocationService`, `TeleportSafetyStatus`)
- Centralized asynchronous 3-second teleport warmup.
- Cancellation triggers: movement ($>0.5$ blocks), taking damage, or disconnecting.
- Destination safety classifier: validates block solidity, air clearance, lava/fire hazards, void thresholds ($y < -64$), and unloaded worlds.

---

## 7. Storage Architecture & Persistence Map

ServerOS maintains structured data inside `plugins/ServerOS/`:

| Directory / Category | Purpose | Format | Thread Model | Authoritative Source |
|---|---|---|---|---|
| `data/homes/` | Player set homes (`<uuid>.yml`) | YAML | Async I/O | `HomeService` |
| `data/warps/` | Server warps (`<warp_name>.yml`) | YAML | Async I/O | `WarpService` |
| `data/players/profiles/` | Core player profiles (`<uuid>.yml`) | YAML | Async I/O | `PlayerProfileService` |
| `data/players/punishments/` | Moderation history (`<uuid>.yml`) | YAML | Async I/O | `PunishmentService` |
| `data/inventory/` | Offline player inventory snapshots | YAML | Async I/O | `OfflineInventoryService` |
| `data/staff/recovery/` | Staff mode crash recovery records | YAML | Async I/O | `StaffModeService` |
| `data/staff/preferences/` | Staff toggle preferences (`<uuid>.yml`) | YAML | Async I/O | `StaffPreferenceService` |
| `data/ranks/` | Internal mode rank definitions | YAML | Async I/O | `InternalRankProvider` |
| `data/rank-assignments/` | Internal mode player rank assignments | YAML | Async I/O | `InternalRankProvider` |
| `data/scoreboard-preferences/` | Personal sidebar toggle states | YAML | Async I/O | `ScoreboardPreferenceService` |
| `data/chat-preferences/` | Active channels, mentions, ignore lists | YAML | Async I/O | `ChatPreferencesService` |

---

## 8. Threading Model & Concurrency Guardrails

To prevent server tick stalls and asynchronous race conditions, ServerOS adheres to a strict threading separation:

### Main Server Thread (Synchronous)
- Bukkit/Paper API player mutations (`player.teleport()`, `player.setGameMode()`, `player.setPlayerListOrder()`).
- Scoreboard objective and team mutations.
- GUI inventory creation, opening, and button rendering.
- Sound playback (`player.playSound()`) and action-bar dispatch (`player.sendActionBar()`).
- World block inspections for teleport safety.

### Asynchronous Thread Pool (CompletableFuture / Netty Workers)
- Disk I/O operations (`StorageService.loadData()`, `StorageService.saveData()`).
- Configuration file reloading and parsing.
- Chat parsing, regex evaluation, mention discovery, and caps analysis during `AsyncChatEvent`.
- Database query execution and external HTTP webhook dispatch.

---

## 9. Security & Anti-Exploit Summary

1. **Storage Path Traversal Protection**: `ValidationUtils.isSafeStorageKey` strictly rejects path traversal attempts (`../`, `..\`, `/`, `\`, null bytes).
2. **Staff Tool PDC Verification**: Staff items contain PersistentDataContainer tokens binding the item to the specific player UUID and session UUID. Tools from old sessions or other players are immediately cancelled and cleared.
3. **Inventory Cursor Safety**: Live inventory viewing validates session tokens and cleans up cursor items on close, preventing item cloning or deletion.
4. **Offline Inventory Stale Overwrite Protection**: Offline inventory edits check timestamps and active session tokens. If the player logs in while an admin edits their offline inventory, edits are rejected to prevent state corruption.
5. **Staff Hierarchy Enforcement**: `StaffAuthorityService` and `RankAuthorizationService` prevent lower-authority staff from punishing, vanishing against, or modifying ranks of higher-authority staff.
6. **Vanish Information Leakage Prevention**: Vanished players are completely excluded from tablist counts (`<visible_players>`), join/quit announcements, scoreboard player counts, mentions, and command tab-completions for unauthorized viewers.
7. **Chat MiniMessage Exploit Prevention**: Regular players have all tags escaped via `MiniMessage.escapeTags()`. Color-permitted players have dangerous tags (`click:run_command`, `hover`, `insertion`) stripped before rendering.

---

## 10. Dependency & API Matrix

From `build.gradle.kts`:

| Dependency | Version | Scope | Purpose |
|---|---|---|---|
| `io.papermc.paper:paper-api` | `26.2.build.112-stable` | `compileOnly` / `testImplementation` | Core server API, Adventure Component, MiniMessage, `playerListOrder`, `NumberFormat.blank()`. |
| `net.luckperms:api` | `5.5` | `compileOnly` / `testImplementation` | Official LuckPerms permission and rank integration. |
| `com.github.MilkBowl:VaultAPI` | `1.7` | `compileOnly` | Economy integration for balances in scoreboards and menus. |
| `org.bstats:bstats-bukkit` | `3.2.1` | `implementation` (shaded) | Anonymous plugin metrics. |
| `org.junit.jupiter:junit-jupiter` | `5.11.4` | `testImplementation` | Unit testing engine. |
| `org.assertj:assertj-core` | `3.27.3` | `testImplementation` | Fluent test assertions. |
| `org.mockito:mockito-core` | `5.15.2` | `testImplementation` | Mocking framework for Bukkit/Paper entities. |

---

## 11. Next Phase: Phase 11 — Spawn Module

### Phase Objective
Build a production-grade, highly configurable, GUI-first Spawn management module for ServerOS.

### Functional Scope
1. **Spawn Point Management**: Global server spawn, world-specific spawns, first-join spawn location.
2. **Rank & Group Spawns**: Priority-ordered group spawns (e.g. VIP spawn, Staff spawn) integrating with Phase 7 `RankService`.
3. **Respawn Handling**: Configurable player respawn routing (`BED` $\to$ `ANCHOR` $\to$ `GROUP_SPAWN` $\to$ `WORLD_SPAWN` $\to$ `GLOBAL_SPAWN`).
4. **Void-Fall Protection**: Automatically teleports falling players to spawn before dying in the void (configurable per world).
5. **Interactive GUI (`SpawnSettingsGui`)**: 36-slot administrative GUI for setting spawns, testing arrival points, toggling void protection, and setting respawn priorities.
6. **Commands & Permissions**: `/spawn`, `/setspawn`, `/spawn reload`, `/firstspawn`, `/setfirstspawn`.

### Architecture to Reuse
- `LocationService` & `TeleportSafetyStatus`: Use shared 3-second warmup and safe destination checks.
- `RankService`: Query player effective rank weights for group spawn resolution.
- `StorageService`: Persist spawn coordinates in `data/spawn/` with atomic YAML storage.
- `GuiService`: Implement `SpawnSettingsGui`.

---

## 12. Antigravity / Gemini Engineering Rules for Continuation

When continuing development in a new conversation, strictly adhere to these rules:

1. **Inspect Before Modifying**: Never assume file locations or API contracts. Read the codebase first.
2. **Follow Approved Plans**: Write comprehensive implementation plans for each phase before creating code.
3. **Paper 26.2 Public APIs Only**: Never use internal CraftBukkit NMS code unless explicitly justified.
4. **Single Source of Truth**: Never duplicate data structures (e.g. reuse `PunishmentService` for mutes, `StaffChatService` for staff chat, `RankService` for ranks).
5. **Scoreboard Isolation**: Tablist must never touch scoreboard teams for sorting (`player.setPlayerListOrder(int)` only).
6. **Signed Chat Preservation**: Chat envelope formatting belongs in `ChatRenderer`, preserving semantic messages.
7. **Thread Safety**: Keep Bukkit API calls on the main thread; keep disk I/O on async worker threads.
8. **Regression Testing**: Write thorough unit and integration tests for every new class. Run `./gradlew clean test check build` and ensure 100% tests pass.
9. **Documentation**: Keep docs (`docs/modules/`, `command-reference.md`, `permission-reference.md`, `README.md`, `CHANGELOG.md`, `progress.txt`) synchronized.
10. **One Phase at a Time**: Complete, verify, and commit the active phase before starting the next.
