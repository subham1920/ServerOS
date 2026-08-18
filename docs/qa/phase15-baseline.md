# ServerOS — Phase 15 Baseline

**Date**: 2026-08-18  
**Branch**: `feature/adversarial-qa` (created from `main` at `f0e8cd2`)  
**Base Commit**: `f0e8cd2 docs: update contributing guide with canonical branch policy`  
**Safety Tag**: `serveros-pre-consolidation` (`dba8720`)  

---

## 1. Environment & Toolchain

- **Operating System**: Linux 7.1.8-arch1-3 (amd64)
- **Java Runtime**: OpenJDK Runtime Environment Temurin-25.0.4+7 (Java 25 LTS)
- **Gradle Version**: Gradle 9.6.1 (Kotlin DSL 2.3.21, Groovy 4.0.32)
- **Target Platform**: Paper 26.2 (`io.papermc.paper:paper-api:26.2.build.112-stable`)
- **Third-Party APIs**:
  - LuckPerms API: `net.luckperms:api:5.5`
  - Vault API: `com.github.MilkBowl:VaultAPI:1.7`
  - bStats Metrics: `org.bstats:bstats-bukkit:3.2.1`
- **Testing Framework**:
  - JUnit 5 BOM: `5.11.4` (`junit-jupiter`)
  - AssertJ: `3.27.3`
  - Mockito Core & JUnit Jupiter: `5.15.2`

---

## 2. Baseline Test Execution Results

Command executed:
```bash
./gradlew test --rerun
```

### Metrics:
- **Total Tests Executed**: 397
- **Passed**: 397
- **Failed**: 0
- **Skipped**: 0
- **Success Rate**: 100.0%
- **Test Duration**: 37.780s
- **Total Build Duration**: 41s
- **Compiler Warnings**: 0 compilation errors; 0 checkstyle violations

---

## 3. Subsystem Test Distribution (397 Baseline Tests)

- **Core Architecture & Platform**: 34 tests
  - Storage (JSON & YAML atomic providers, path traversal filters): 6 tests
  - Permissions & Authority (`DefaultAuthorityResolver`, provider delegations): 11 tests
  - Configuration, Schedulers, Cooldowns, Location, Validation: 17 tests
- **Homes Module**: 21 tests
- **TPA Module**: 14 tests
- **Warps Module**: 20 tests
- **Player Management Module**: 36 tests
- **Inventory Viewer & Offline Administration**: 28 tests
- **Staff Mode Module**: 32 tests
- **Ranks & Permissions Module**: 42 tests
- **Tablist Module**: 21 tests
- **Scoreboard Module**: 34 tests
- **Chat Module**: 24 tests
- **Spawn Module**: 38 tests
- **Player GUI Module**: 23 tests
- **Server Utilities Module**: 23 tests
- **Integration & Compatibility Suites**: 31 tests
  - `AuthorityResolverPrecedenceTest` (6 tests)
  - `AuthorityResolverWithoutPlayerManagementTest` (4 tests)
  - `RankModuleDisabledFallbackTest` (1 test)
  - `BanMaintenancePrecedenceTest` (3 tests)
  - `ReloadTaskLifecycleTest` (1 test)
  - `SharedMessageSanitizerCompatibilityTest` (5 tests)
  - `SoundUtilsCompatibilityTest` (2 tests)
  - `TeleportSafetyRegressionTest` (4 tests)
  - `ActualModuleCountConsistencyTest` (2 tests)
  - `ModuleDisableCrossDependencyTest` (2 tests)
  - `StaffModeEntryAtomicSafetyTest` (1 test)

---

## 4. Initial Integrity Status

Working tree is clean, branch is `feature/adversarial-qa` tracking local `main`, all 13 feature modules + Core platform pass baseline verification with zero regressions.
