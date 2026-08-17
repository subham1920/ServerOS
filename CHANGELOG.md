# Changelog

All notable changes to the ServerOS project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [0.1.0-SNAPSHOT] - 2026-08-17

### Added
- **Phase 0 (Core Architecture)** complete initialization.
- Gradle Kotlin DSL build system targeting **Java 25** and **Paper 26.2** (`26.2.build.112-stable`).
- Standard Bukkit/Spigot `plugin.yml` descriptor (`api-version: '26.2'`) ensuring cross-compatibility across Paper and Spigot.
- Dynamic `ModuleManager` with topological dependency sorting (DAG) and lifecycle states (`UNLOADED`, `LOADED`, `ENABLED`, `DISABLED`, `FAILED`).
- `ConfigurationService` managing `config.yml`, `messages.yml`, `modules.yml`, and isolated module configurations with atomic save operations.
- `MessageService` powered by **Adventure 5** and **MiniMessage** with global and contextual tag resolution.
- Asynchronous non-blocking `StorageService` with pluggable `YamlStorageProvider` and `JsonStorageProvider`, featuring path-traversal security guards and atomic file replacement.
- Pluggable `PermissionService` with native **LuckPerms 5.5** provider and internal fallback provider.
- `IntegrationService` with runtime detection and hooking for **LuckPerms** and **Vault** (Economy, Permissions, Chat).
- `SchedulerService` wrapping asynchronous and synchronous task scheduling across Paper and Spigot.
- Thread-safe `CooldownService` for high-concurrency player cooldowns.
- `LocationService` with safety validation (hazardous block and void protection) and map serialization.
- Reusable `GuiService` inventory GUI framework with click/drag safety and item duplication prevention.
- Master `/serveros` administrative command (`help`, `reload`, `version`, `modules`, `info`, `debug`).
- Anonymous aggregate telemetry with **bStats** (shaded and relocated).
- Automated unit test suite with 24 passing tests across core services.
- Comprehensive technical documentation and developer guides under `docs/`.
