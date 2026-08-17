# Module Lifecycle & Contract

Every internal module in ServerOS implements `ServerOSModule` and typically extends `AbstractModule`.

---

## 1. Lifecycle States

```
UNLOADED ──> LOADED ──> ENABLED ──> DISABLED
   │            │          │
   └────────────┴──────────┴────────> FAILED
```

- **UNLOADED**: Module registered in `ModuleManager`.
- **LOADED**: Resources and configurations loaded during plugin load.
- **ENABLED**: Listeners, commands, and tasks registered and active.
- **DISABLED**: Cleanly unhooked on plugin disable or configuration toggle.
- **FAILED**: An unhandled exception was caught; isolated from other modules.

---

## 2. Topological Dependency Sorting

Modules declare dependencies using `ModuleMetadata`:
```java
ModuleMetadata.builder("tpa", "TPA")
    .dependencies(List.of("core"))
    .optionalDependencies(List.of("teleport"))
    .build();
```

`ModuleManager` sorts modules into a directed acyclic graph (DAG), guaranteeing all prerequisite modules are loaded and enabled before dependents.
