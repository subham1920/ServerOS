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

---

## 3. Reload Lifecycle Contract

During runtime configuration reloads (`/serveros reload`):
1. Configuration files are re-read and parsed.
2. Module `onReload()` lifecycle hooks are dispatched.
3. Config-derived tasks and schedulers must cancel existing tasks prior to rescheduling.
4. Persistent runtime state (maintenance state, player session preferences, active punishment caches) is preserved.

---

## 4. Graceful Degradation & Optional Dependencies

When optional dependencies are absent or disabled:
- Downstream modules detect availability via `plugin.getModuleManager().getModule(id)` and `ModuleState.ENABLED`.
- Consumers gracefully fall back to deterministic default models (e.g. `EffectiveRank.defaults("none")`) or safely hide interactive navigation components.
- Zero exceptions or NPEs are thrown under any arbitrary module disable combination.

