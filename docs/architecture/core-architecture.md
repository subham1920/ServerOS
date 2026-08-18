# Core Architecture

ServerOS is built on a modular monolith architectural pattern.

---

## 1. Subsystems Overview

```
ServerOS (JavaPlugin / ServerOSAPI)
├── ModuleManager
│   └── Dependency DAG Topological Sorter
├── ConfigurationService
│   ├── config.yml
│   ├── messages.yml
│   ├── modules.yml
│   └── modules/<module-id>.yml
├── MessageService (Adventure 5 / MiniMessage)
│   └── PlaceholderRegistry
├── StorageService
│   ├── YamlStorageProvider (Default)
│   └── JsonStorageProvider
├── PermissionService
│   ├── LuckPermsPermissionProvider (Native LP 5.5)
│   └── InternalPermissionProvider (Bukkit fallback)
├── IntegrationService
│   ├── LuckPermsIntegration
│   └── VaultIntegration (Economy / Chat / Permissions)
├── CommandService
│   └── ServerOSMasterCommand (/serveros)
├── GuiService
│   └── GuiListener (Exploit & Duplication Protection)
├── SchedulerService (Async & Sync Execution)
├── CooldownService (Thread-Safe Concurrent Cooldowns)
├── AuthorityResolver (Centralized Authority Hierarchy)
│   └── DefaultAuthorityResolver (Console > OP > serveros.authority.<N> > Rank Weight > 0)
├── MessageSanitizer (Reusable Tag & Formatting Sanitizer)
├── SoundUtils (Centralized Safe Audio Dispatcher)
├── ConfirmModalGui (Standardized Confirmation Modal)
├── LocationService (Safe Teleport Validation)
└── MetricsService (bStats Aggregated Telemetry)
```

---

## 2. Asynchronous Execution Model

To guarantee 20 TPS server performance:
- All disk reads and writes use asynchronous `CompletableFuture` methods via `StorageService`.
- File writes use an atomic temporary-file-and-rename strategy to eliminate file corruption risks.
- Database access does not block the main server thread.

---

## 3. Platform Compatibility

ServerOS targets **Paper 26.2** while maintaining compatibility with **Spigot 26.2**:
- Commands use dynamic registration into the server `CommandMap`.
- Messages render with MiniMessage and dispatch to Adventure `Audience` instances on Paper, while falling back safely on Spigot.
- Schedulers dispatch tasks asynchronously across both platforms.
