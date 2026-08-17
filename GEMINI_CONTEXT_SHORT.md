# ServerOS — Development Context & Continuation Prompt

## Project Identity
- **Project**: ServerOS (`net.serveros`)
- **Type**: Modular all-in-one server administration & QoL plugin for Minecraft (Paper 26.2, Java 25, Gradle 9.6.1 Kotlin DSL).
- **Core Principles**: Modular monolith (one JAR), GUI-first, Paper 26.2 public APIs only (zero NMS), LuckPerms-first with standalone fallback, Adventure/MiniMessage native, async I/O.
- **Repository**: `https://github.com/subham1920/ServerOS.git` (Current branch: `main`, latest commit: `6701d99`).
- **Test Status**: **265 / 265 passing unit & integration tests** across 11 completed modules.

---

## Completed Phases Matrix (Phases 0–10)

| Module | Key Architecture & APIs | Storage / Services Reused | Tests |
|---|---|---|---|
| **Phase 0: Core** | `ModuleManager`, `ConfigurationService`, `MessageService`, `StorageService` (YAML/JSON async), `GuiService`, `CommandService`, `LocationService`, `TeleportSafetyStatus`. | Shared core infrastructure | 11 |
| **Phase 1: Homes** | Multi-home engine, numeric limit permissions (`serveros.homes.limit.<n>`), `HomesGui` (54-slot). | `data/homes/<uuid>.yml`, `LocationService` | 22 |
| **Phase 2: TPA** | Non-blocking TPA/TPA-Here state machine, timeout scheduler, `/tpatoggle`, `TpaGui`. | Memory state + `data/tpa-preferences/` | 26 |
| **Phase 3: Warps** | Global warps, category/icon customization, permission gating, `WarpsGui` (54-slot). | `data/warps/<warp>.yml`, `LocationService` | 32 |
| **Phase 4: Players** | Moderation suite (Ban, Mute, Warn, Kick, Freeze), `StaffAuthorityService`, `PlayerProfileGui`. | `data/players/`, `PunishmentService` | 39 |
| **Phase 5: Inventory** | Live online viewing, offline inventory async sync, session tokens, audit logging, `OfflineInventoryGui`. | `data/inventory/`, `PlayerProfile` | 26 |
| **Phase 6: Staff** | Atomic Staff Mode, 9 session PDC tools, multi-tier vanish (`serveros.staff.vanish.see`), spectate, crash recovery. | `data/staff/`, `StaffChatService` | 29 |
| **Phase 7: Ranks** | Dual-mode: `InternalRankProvider` (DAG inheritance, cycle detection) vs `LuckPermsRankProvider` (LuckPerms 5.5 API), `RanksGui`. | `data/ranks/`, `PermissionService` | 21 |
| **Phase 8: Tablist** | Native Paper `player.setPlayerListOrder(int)` (100% Scoreboard decoupled), header/footer formatting, vanish privacy filter. | `TablistOrderCalculator`, `RankService` | 21 |
| **Phase 9: Scoreboard** | Paper 26.2 `NumberFormat.blank()` (no red numbers), stateful session lifecycle (`UNOWNED` $\to$ `ACTIVE` $\to$ `RESTORED`), takeover policy (`YIELD`), `ScoreboardSettingsGui`. | `ScoreboardService`, `VaultIntegration` | 22 |
| **Phase 10: Chat** | Deterministic `ChatPipeline`, Adventure `ChatRenderer` (signed chat preserved), `@Player` mentions, anti-spam, proximity channels, ignore list, `ChatSettingsGui`. | `PunishmentService`, `StaffChatService` | 16 |

---

## Critical Architectural Invariants & Rules

1. **Paper 26.2 Public API Only**: No NMS / internal CraftBukkit imports. Use `io.papermc.paper:paper-api:26.2.build.112-stable`.
2. **Scoreboard Isolation**: Tablist must NEVER use scoreboard teams for sorting (`player.setPlayerListOrder(int)` only).
3. **Signed Chat Semantics**: Visual formatting (prefixes, suffixes, hover stats, click suggestions) belongs inside `ServerOSChatRenderer`. Do NOT mutate `event.message()` merely to apply formatting.
4. **Single Authoritative Source**:
   - Mutes $\to$ Phase 4 `PunishmentService`
   - Freeze $\to$ Phase 4 `PlayerFreezeService`
   - Staff Chat $\to$ Phase 6 `StaffChatService`
   - Ranks & Prefixes $\to$ Phase 7 `RankService`
   - Vanish Status $\to$ Phase 6 `VanishService`
   - Teleport Safety & Warmups $\to$ Core `LocationService`
5. **Thread Safety**: All Bukkit/Paper player API calls, scoreboards, tablist, GUIs, and sounds must run on the **Main Server Thread**. Disk I/O and serialization must run asynchronously via `StorageService`.
6. **GUI Security**: All GUIs extend `Gui`, using `GuiButton` which automatically prevents item dragging, shift-clicking, number-key hotbar swapping, and inventory drop duplication.
7. **Validation & Storage Safety**: Always sanitize storage keys via `ValidationUtils.isSafeStorageKey(key)` to prevent path traversal (`../`).

---

## Next Milestone: Phase 11 — Spawn Module

When prompted to continue development:
1. Review the Phase 11 requirements (World spawn, first-join spawn, group/rank spawns, respawn priority routing, void-fall protection, `SpawnSettingsGui`).
2. Produce a comprehensive implementation plan before writing code.
3. Reuse `LocationService` for safe 3-second teleport warmups, `RankService` for priority group spawns, `StorageService` for async persistence, and `GuiService` for the 36-slot administrative GUI.
4. Build, test, and verify with `./gradlew clean test check build` before committing.
