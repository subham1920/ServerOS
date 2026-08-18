# ServerOS — Phase 15 & 15.5 Discovered & Resolved Issues Log

**Date**: 2026-08-18
**Branches**: `feature/adversarial-qa`, `feature/security-remediation`

---

## 1. Issue Summary Matrix

| Bug ID | Severity | Module | Verification Class | Reproduction Mode | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **BUG-P15-001** | `MEDIUM` | `staff` | `INTEGRATION` | `automated` | `RESOLVED` |
| **BUG-P15-002** | `LOW` | `tablist` | `INTEGRATION` | `automated` | `RESOLVED` |
| **BUG-P16-001** | `CRITICAL` | `ranks` | `INTEGRATION` | `automated` | `RESOLVED` |
| **BUG-P16-002** | `HIGH` | `core` | `INTEGRATION` | `automated` | `RESOLVED` |
| **BUG-P16-003** | `HIGH` | `spawn` | `INTEGRATION` | `automated` | `RESOLVED` |
| **BUG-P16-004** | `MEDIUM` | `utilities` | `INTEGRATION` | `automated` | `RESOLVED` |
| **BUG-P16-005** | `MEDIUM` | `chat` | `AUTOMATED` | `automated` | `RESOLVED` |
| **BUG-P16-006** | `MEDIUM` | `homes` | `INTEGRATION` | `automated` | `RESOLVED` |
| **BUG-P16-007** | `LOW` | `inventory` | `INTEGRATION` | `automated` | `RESOLVED` |
| **BUG-P16-008** | `INFO` | `core` | `STATIC AUDIT` | `static-audit` | `RESOLVED` |

---

## 2. Issue Details & Remediations

### BUG-P15-001: StaffInventoryService NamespacedKey Constructor Crash Outside Live Plugin Classloader
- **Severity**: `MEDIUM`
- **Module**: `StaffModule` (`StaffInventoryService`)
- **Verification Class**: `[INTEGRATION]`
- **Reproduction Mode**: `automated`
- **Root Cause**: `new NamespacedKey(plugin, "staff_tool_type")` invoked Bukkit plugin reflection instead of string namespace constructor.
- **Fix**: Updated `StaffInventoryService` constructor to safely evaluate `(plugin.getName() != null) ? plugin.getName().toLowerCase() : "serveros"` and use `new NamespacedKey(namespace, key)`.
- **Regression Test**: `net.serveros.security.StaffToolSpoofSecurityTest`.
- **Status**: `RESOLVED`

---

### BUG-P15-002: Tablist Concurrency Stress Latch Timeout Under Heavy Test Load
- **Severity**: `LOW`
- **Module**: `TablistModule` (`TablistConcurrencyTest`)
- **Verification Class**: `[INTEGRATION]`
- **Reproduction Mode**: `automated`
- **Root Cause**: Under heavily throttled test runners executing 8,000 asynchronous player updates and invalidations, a 10-second latch await occasionally timed out.
- **Fix**: Adjusted latch timeout to 30 seconds.
- **Regression Test**: `net.serveros.modules.tablist.integration.TablistConcurrencyTest`.
- **Status**: `RESOLVED`

---

### BUG-P16-001: InternalRankProvider Asynchronous Rank Loading & Initialization Race
- **Severity**: `CRITICAL`
- **Module**: `RanksModule` (`InternalRankProvider`)
- **Verification Class**: `[INTEGRATION]`
- **Reproduction Mode**: `automated`
- **Reproduction**: During startup, `InternalRankProvider.init()` invoked `loadAllRanks()`, which fired uncollected `storageService.loadData("ranks", key)` futures in a loop without aggregating them into a single `CompletableFuture`. The `init()` completion callback checked `ranksCache.isEmpty()` before background storage reads completed, falsely concluding storage was empty and overwriting existing custom default rank records with fresh defaults.
- **Expected**: Storage loading futures must be aggregated with `CompletableFuture.allOf(...)` and chained via `.thenCompose(...)` before evaluating cache emptiness.
- **Root Cause**: Uncollected background futures in `loadAllRanks()`.
- **Fix**: Refactored `loadAllRanks()` to return `CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))` and composed in `init()`.
- **Regression Test**: `net.serveros.remediation.InternalRankProviderLoadingTest` (5 test methods).
- **Status**: `RESOLVED`

---

### BUG-P16-002: DefaultAuthorityResolver Blocking Bukkit Main Thread with .join()
- **Severity**: `HIGH`
- **Module**: `Core` (`DefaultAuthorityResolver`)
- **Verification Class**: `[INTEGRATION]`
- **Reproduction Mode**: `automated`
- **Reproduction**: `DefaultAuthorityResolver.getAuthority()` called `rankMod.getRankService().getPlayerEffectiveRank(playerUuid).join()`. On cold lookups or cache misses on the main server thread, this blocked the server tick loop waiting for async storage I/O.
- **Expected**: Authority checks on the main server thread must be strictly non-blocking (O(1) in-memory resolution).
- **Root Cause**: Invocation of `.join()` on async CompletableFuture inside synchronous authority resolver.
- **Fix**: Added synchronous `RankService.getCachedPlayerEffectiveRank(playerUuid)` which returns in-memory cached rank or default without blocking; updated `DefaultAuthorityResolver` to query cached rank synchronously.
- **Regression Test**: `net.serveros.remediation.AuthorityResolverNonBlockingTest` (4 test methods).
- **Status**: `RESOLVED`

---

### BUG-P16-003: SpawnModule Startup Timing Window in Async Spawn Location Listener
- **Severity**: `HIGH`
- **Module**: `SpawnModule` (`SpawnService`, `SpawnSpawnLocationListener`)
- **Verification Class**: `[INTEGRATION]`
- **Reproduction Mode**: `automated`
- **Reproduction**: `SpawnModule` enabled listeners before `SpawnService.init()` completed loading spawn points from disk. If a player joined immediately on a slow server, `onAsyncPlayerSpawnLocation` read an empty spawn cache and fell back to vanilla spawn rather than configured first-join or global spawn.
- **Expected**: Async spawn listener should await service readiness before evaluating spawn points.
- **Root Cause**: Startup lifecycle timing gap between asynchronous cache population and listener registration.
- **Fix**: Added `initFuture` (`CompletableFuture<Void>`) and timeout-bounded `awaitReady(timeoutMillis)` to `SpawnService`; `SpawnSpawnLocationListener` checks `if (!spawnService.isInitialized()) spawnService.awaitReady(1000)`.
- **Regression Test**: `net.serveros.remediation.SpawnStartupReadinessTest` (3 test methods).
- **Status**: `RESOLVED`

---

### BUG-P16-004: UtilityAuthorizationService Blocking Pre-Login Async Threads with .join()
- **Severity**: `MEDIUM`
- **Module**: `ServerUtilitiesModule` (`UtilityAuthorizationService`)
- **Verification Class**: `[INTEGRATION]`
- **Reproduction Mode**: `automated`
- **Reproduction**: During pre-login maintenance validation, `UtilityAuthorizationService.hasPermission(UUID, permission)` called `rankMod.getRankService().getEffectivePermissions(playerUuid).join()`, blocking Netty pre-login threads during high-concurrency login bursts.
- **Expected**: Offline permission checks during pre-login must use synchronous in-memory/cached evaluation without thread blocking.
- **Root Cause**: `.join()` call on `getEffectivePermissions()` CompletableFuture in pre-login code path.
- **Fix**: Added synchronous `hasPermission(UUID, permission)` to `RankProvider`, `RankService`, `InternalRankProvider`, and `LuckPermsRankProvider`; replaced `.join()` in `UtilityAuthorizationService`.
- **Regression Test**: `net.serveros.remediation.MaintenancePreLoginNonBlockingTest`.
- **Status**: `RESOLVED`

---

### BUG-P16-005: MentionService Tag Sanitization & Escaping Vulnerability
- **Severity**: `MEDIUM`
- **Module**: `ChatModule` (`MentionService`)
- **Verification Class**: `[AUTOMATED]`
- **Reproduction Mode**: `automated`
- **Reproduction**: `MentionService.processMentions` substituted candidate player names directly into `<yellow>@<player></yellow>` via raw `.replace("<player>", target.getName())`. If a player's display name or username contained MiniMessage syntax, it could inject formatting or click events.
- **Expected**: Player names must be escaped before interpolation.
- **Root Cause**: Raw string replacement into MiniMessage format template.
- **Fix**: Wrapped `target.getName()` with `MiniMessage.miniMessage().escapeTags(target.getName())` prior to string replacement.
- **Regression Test**: `net.serveros.remediation.MentionTagEscapingTest` (2 test methods).
- **Status**: `RESOLVED`

---

### BUG-P16-006: HomeTeleportListener Incorrect Cancellation Message on Damage
- **Severity**: `MEDIUM`
- **Module**: `HomesModule` (`HomeTeleportService`, `HomeTeleportListener`)
- **Verification Class**: `[INTEGRATION]`
- **Reproduction Mode**: `automated`
- **Reproduction**: `HomeTeleportListener.onEntityDamage` cancelled warmups via `teleportService.cancelTeleport(uuid, true)`, which hardcoded `"homes.teleport.cancelled-movement"` notification to the player.
- **Expected**: Damage cancellation should notify the player with `"homes.teleport.cancelled-damage"`.
- **Root Cause**: Lack of cancellation reason or message key parameter in `HomeTeleportService.cancelTeleport`.
- **Fix**: Added `"homes.teleport.cancelled-damage"` to `messages.yml`, added `cancelTeleport(UUID, boolean, String messageKey)` overload in `HomeTeleportService`, and called with damage key from `HomeTeleportListener`.
- **Regression Test**: `net.serveros.remediation.HomeTeleportDamageCancellationTest` (2 test methods).
- **Status**: `RESOLVED`

---

### BUG-P16-007: InventoryService Deleting Pending Updates on Conflicted Join
- **Severity**: `LOW`
- **Module**: `InventoryViewerModule` (`InventoryService`)
- **Verification Class**: `[INTEGRATION]`
- **Reproduction Mode**: `automated`
- **Reproduction**: In `InventoryService.processPendingUpdatesOnJoin`, storage was deleted unconditionally even if partial updates remained in `remaining`.
- **Expected**: Storage should only be deleted if all pending updates are fully processed (`remaining.isEmpty()`), otherwise remaining updates must be saved.
- **Root Cause**: Unconditional `deleteData` call.
- **Fix**: Added check `if (remaining.isEmpty()) deleteData else saveData(remaining)`.
- **Status**: `RESOLVED`

---

### BUG-P16-008: Plugin Description Permissions Default vs Internal Authority Hierarchy
- **Severity**: `INFORMATIONAL`
- **Module**: `Core` (`plugin.yml`)
- **Verification Class**: `[STATIC AUDIT]`
- **Reproduction Mode**: `static-audit`
- **Analysis**: Standard Bukkit `plugin.yml` sets `default: op` on administrative nodes. In ServerOS, administrative commands enforce programmatic `AuthorityResolver` checks (`canExecuteSensitiveAction`, `hasAuthorityOver`) preventing unauthorized OP abuse when numerical authority is lower.
- **Status**: `RESOLVED`
