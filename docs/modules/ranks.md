# Ranks & Permissions Module Documentation

The **Ranks & Permissions Module** (`net.serveros.modules.ranks`) provides a production-grade, GUI-first rank and permission management platform for ServerOS. It seamlessly bridges native ServerOS rank functionality with LuckPerms 5.5 while preserving strict provider separation and zero data duplication.

---

## 1. Provider Model & Authority Architecture

### LuckPerms Mode (Authoritative Integration)
When LuckPerms is detected on the server:
- **Authoritative Provider**: LuckPerms is 100% authoritative for all permissions, inheritance, and metadata.
- **API Delegation**: ServerOS queries LuckPerms `CachedPermissionData` and `CachedMetaData` directly via official APIs (`net.luckperms:api:5.5`).
- **No Mirroring**: ServerOS never duplicates LuckPerms groups or permissions into ServerOS storage.
- **Real-Time Invalidation**: Listens to LuckPerms `EventBus` (`UserDataRecalculateEvent`, `GroupDataRecalculateEvent`, `NodeAddEvent`, `NodeRemoveEvent`) for dynamic cache eviction.

### Internal Mode (Standalone Fallback)
When LuckPerms is absent:
- **Authoritative Provider**: ServerOS internal rank engine is 100% authoritative.
- **DAG Inheritance**: Employs DFS cycle detection to prevent circular inheritance ($A \to B \to A$).
- **Deterministic 9-Step Evaluation**:
  1. Direct User Explicit Deny (`false`)
  2. Direct User Explicit Allow (`true`)
  3. Primary Rank Explicit Deny (`false`)
  4. Primary Rank Explicit Allow (`true`)
  5. Inherited Parent Ranks Deny (`false`) (highest weight first)
  6. Inherited Parent Ranks Allow (`true`) (highest weight first)
  7. Wildcard Node Matching (`serveros.homes.*`)
  8. Default Rank Permissions
  9. Server Default / `isOp()`
- **Storage**: Backed by `StorageService` (`data/ranks/<id>.yml`, `data/rank-assignments/<uuid>.yml`, `data/user-permissions/<uuid>.yml`).

---

## 2. Effective Rank Abstraction

All downstream consumers (Chat, Tablist, Scoreboard, Staff Mode, Player Management) interact with the immutable `EffectiveRank` domain record:

```java
public record EffectiveRank(
        String providerName,      // "LuckPerms" or "Internal"
        String primaryGroupId,    // e.g. "admin", "moderator", "default"
        String displayName,       // MiniMessage formatted display name
        int weight,               // Resolved integer weight / authority
        String prefix,            // MiniMessage formatted prefix
        String suffix,            // MiniMessage formatted suffix
        Map<String, String> metadata, // Provider metadata
        boolean isTemporary,      // Whether assignment is temporary
        long expirationTimestamp  // Expiration epoch ms (0 if permanent)
) {}
```

---

## 3. Temporary Ranks & Expiration Engine

- **LuckPerms Mode**: Uses LuckPerms `InheritanceNode.builder().expiry(...)`.
- **Internal Mode**: Min-heap scheduled one-shot timer targeting the nearest upcoming expiration + lazy evaluation on player action. Zero per-tick polling overhead.

---

## 4. Centralized Rank Authorization (`RankAuthorizationService`)

Protects all mutations server-side across GUIs and commands:
- $\text{actorAuthority} > \text{rankWeight}$ (cannot create, edit, or delete ranks with weight $\ge$ actor authority).
- $\text{actorAuthority} > \text{targetAuthority}$ and $\text{actorAuthority} > \text{rankWeight}$ (cannot assign ranks to higher/equal staff or assign ranks equal/above actor authority).
- Default rank cannot be deleted.
- Deleting an internal rank with active members migrates all assigned players to the replacement rank.

---

## 5. GUI Suite (Slots & Controls)

- **`RanksGui` (54 slots)**: Paginated overview of all ranks, provider badge, create rank shortcut.
- **`RankEditorGui` (36 slots)**: Attribute editor for display name, prefix, suffix, weight, color, permissions, inheritance, and deletion.
- **`RankPermissionsGui` (54 slots)**: Paginated permission node manager with toggleable allow/deny badges.
- **`RankInheritanceGui` (36 slots)**: Visual parent rank toggler with real-time DAG cycle detection.
- **`PlayerRankGui` (36 slots)**: Player rank assigner with presets (Permanent, 30m, 1h, 1d, 7d, 30d).
- **`PermissionInspectorGui` (54 slots)**: Effective permission tree inspector with resolution source badges (`DIRECT`, `PRIMARY_RANK`, `INHERITED`, `DEFAULT`, `LUCKPERMS`).
- **`ConfirmRankDeleteGui` (27 slots)**: Modal deletion dialog with migration target selector.

---

## 6. Commands Reference

| Command | Permission | Description |
|---|---|---|
| `/ranks [create <id> <weight>]` | `serveros.ranks.use` | Opens Ranks GUI or creates a new rank |
| `/rank [player]` | `serveros.ranks.view` | Shows rank info or opens PlayerRankGui |
| `/setrank <player> <rank> [duration]` | `serveros.ranks.assign` | Assigns permanent or temporary rank |
| `/delrank <player> <rank>` | `serveros.ranks.remove` | Removes rank and resets to default |
| `/rankinfo <rank>` | `serveros.ranks.view` | Displays detailed rank metadata |
| `/permission <player\|rank> <target> <node> <allow\|deny\|unset>` | `serveros.ranks.permissions.edit` | Modifies permission nodes |
| `/permissions [player]` | `serveros.ranks.permissions.view` | Opens Permission Inspector GUI |
