# Changelog

All notable changes to the **ServerOS** project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [0.4.0-SNAPSHOT] - 2026-08-17 (Phase 3)

### Added
- **Warps Module**:
  - Domain model `Warp` with UUID, creator metadata, normalized lookup name, authoritative `worldUuid`, icon, description, and access types.
  - Access control modes: `PUBLIC`, `PERMISSION_RESTRICTED`, `ADMIN_ONLY`.
  - In-memory `ConcurrentHashMap<String, Warp>` cache with ordered sequential `CompletableFuture` mutation pipeline.
  - Storage persistence under category `"warps"` via `StorageService`.
  - Authoritative world UUID resolution: unloads mark warp as `WORLD_UNAVAILABLE` (rendered as Barrier) while preserving coordinates.
  - GUI-first workflows: `WarpsGui` (54-slot paginated), `WarpEditGui` (admin editor), `WarpConfirmDeleteGui` (modal delete dialog), and `WarpCreationPrompt` (chat session).
  - Commands: `/warp [name]`, `/warps`, `/setwarp [name]`, `/delwarp [name]`, `/warpinfo <name>`.
  - Warmup countdown (5s default), positional-only movement cancellation, damage cancellation, and collision safety validation.
  - Granular permissions (`serveros.warps.use`, `teleport`, `list`, `info`, `create`, `delete`, `edit`, `bypass-warmup`, `bypass-cooldown`, `limit.<N>`, `unlimited`, `admin`, `warp.<name>`).
  - 20 new pure unit and integration tests (total 79 tests passing).
  - Module documentation in `docs/modules/warps.md`.

---

## [0.3.0-SNAPSHOT] - 2026-08-17 (Phase 2)

### Added
- **TPA Module**:
  - Thread-safe `TpaRequest` model with `AtomicReference<TpaState>` CAS state transitions.
  - Centralized 1-second periodic expiration scheduler in `TpaService` with audio/text notifications.
  - Persistent `/tptoggle` preference architecture using `StorageService` (`"preferences"` category) with in-memory caching and restart durability.
  - Shared core `TeleportSafetyStatus` and `LocationService.checkSafety()` collision clearance validator.
  - `TpaTeleportService` with 5s warmup, positional-only movement cancellation (rotation-invariant), damage listener, and destination validation.
  - GUI-first workflows: `TpaPlayerSelectionGui`, `TpaIncomingRequestsGui`, `TpaOutgoingRequestsGui` with player heads and interactive actions.
  - Commands: `/tpa [player]`, `/tpahere [player]`, `/tpaccept [player]`, `/tpdeny [player]`, `/tpcancel [player]`, `/tptoggle`.
  - 14 new pure unit and integration tests (total 59 tests passing).
  - Module documentation in `docs/modules/tpa.md`.

---

## [0.2.0-SNAPSHOT] - 2026-08-17 (Phase 1)

### Added
- **Homes Module**:
  - Immutable `Home` domain model with authoritative `worldUuid` and portable map serialization.
  - Comprehensive `HomeStatus` classification (`SAFE`, `WORLD_UNAVAILABLE`, `UNSAFE_LAVA`, `UNSAFE_FIRE`, `UNSAFE_SUFFOCATION`, `UNSAFE_VOID`, `UNSAFE_LOCATION`).
  - `HomeService` with ordered per-player asynchronous mutation pipelines and granular permission limit resolution (`serveros.homes.limit.<N>`, `serveros.homes.unlimited`).
  - `HomeTeleportService` with configurable warmup countdown, positional-only movement detection, and multi-block collision safety validation.
  - Paginated `HomesGui` (54 slots) with dynamic slot masking, live status item rendering, and deletion confirmation modal (`HomeConfirmDeleteGui`).
  - Interactive chat creation flow (`HomeCreationPrompt`) with timeout and cancellation protection.
  - Commands: `/home [name] [player]`, `/sethome [name] [player]`, `/delhome [name] [player]`, `/homes [player]`, `/homeinfo <name> [player]`.
  - 21 new pure unit and integration tests.
  - Module documentation in `docs/modules/homes.md`.

---

## [0.1.0-SNAPSHOT] - 2026-08-17 (Phase 0)

### Added
- Core architecture for ServerOS targeting Paper 26.2 and Spigot 26.2 on Java 25.
- Modular monolith system with `ModuleManager` and topological DAG dependency sorting.
- Thread-safe `ConfigurationService` with atomic file persistence.
- Adventure 5 / MiniMessage `MessageService` with `PlaceholderRegistry`.
- Pluggable `StorageService` with async `YamlStorageProvider` and `JsonStorageProvider`.
- Pluggable `PermissionService` with native LuckPerms 5.5 provider and Bukkit OP fallback.
- `IntegrationService` detecting and hooking LuckPerms and Vault.
- `CommandService` and `/serveros` master command (`help`, `reload`, `version`, `modules`, `info`, `debug`).
- `GuiService` with anti-duplication `GuiListener`.
- 24 automated unit tests.
