# Spawn Module

The Spawn Module provides an enterprise-grade, GUI-first spawn management platform featuring discrete key storage, deterministic multi-tier routing resolution, Paper 26.2 asynchronous first-join and respawn integration, radius spawn protection, and void rescue.

---

## 1. Overview & Workflows

- **/spawn**: Teleports player to the resolved spawn destination.
- **/spawn info**: Opens the interactive `SpawnInfoGui` displaying active destination coordinates, safety assessment, routing mode, and status.
- **/spawn gui** (or **/spawn admin**): Opens the 36-slot `SpawnSettingsGui` allowing staff to view, set, test teleport, and reset spawn points.
- **/spawn set [global|firstjoin|world|group <rank>]**: Sets a configured spawn point at the player's current location.
- **/spawn reset [global|firstjoin|world|group <rank>]**: Resets / deletes a configured spawn point.
- **/spawn reload**: Hot reloads spawn configuration and flushes in-memory spawn caches.
- **/setspawn [global|firstjoin|world|group <rank>]**: Direct command shortcut for setting spawn points.
- **/delspawn [global|firstjoin|world|group <rank>]**: Direct command shortcut for deleting spawn points.
- **/firstspawn**: Teleports directly to the first-join spawn location.
- **/setfirstspawn**: Direct command shortcut for setting the first-join spawn location.

---

## 2. Spawn Architecture & Routing

ServerOS resolves spawn destinations through a deterministic multi-tier priority matrix:

1. **Group / Rank Spawn**: Matches the player's primary effective rank from Phase 7 `RankService`.
2. **Current World Spawn** (when `WORLD_FIRST` routing mode is active): Matches the world's ServerOS spawn point.
3. **Global Server Spawn**: Authoritative fallback across all worlds.
4. **Current World Spawn** (when `GLOBAL_FIRST` routing mode is active): Fallback if global spawn is unset or unsafe.
5. **Native World Spawn**: Native Minecraft spawn when `fallback-to-vanilla` is enabled.

### Routing Modes
- `GLOBAL_FIRST`: Prioritizes the centralized server spawn across all dimensions.
- `WORLD_FIRST`: Prioritizes the per-world spawn for the dimension the player currently occupies.

---

## 3. Paper 26.2 Modern Contracts

- **First-Join & Forced-Spawn Join Routing**:
  - Leverages `AsyncPlayerSpawnLocationEvent#setSpawnLocation(Location)` to authoritatively position connecting players before entity spawning.
  - Zero teleport calls in `PlayerJoinEvent` ensuring thread safety and eliminating chunk-loading race conditions.
  - `event.isNewPlayer()` detects first-time joiners.
- **Respawn Handling**:
  - Respects vanilla bed and respawn anchor spawns unless explicitly overridden in `modules/spawn.yml`.
  - Sets authoritative respawn target in `PlayerRespawnEvent#setRespawnLocation(Location)`.
  - Executes post-respawn effects, sounds, and actions safely in `PlayerPostRespawnEvent`.

---

## 4. Discrete Storage Schema

Spawn points are persisted as individual files under category `"spawns"`:

| Logical Key | Storage Path | Description |
|---|---|---|
| `global` | `data/spawns/global.yml` | Global server spawn point |
| `first-join` | `data/spawns/first-join.yml` | Spawn point for brand-new players |
| `world_<uuid>` | `data/spawns/world_<uuid>.yml` | Per-world dimension spawn point |
| `group_<rankId>` | `data/spawns/group_<rankId>.yml` | Rank-specific spawn point |

```yaml
id: "global"
type: "GLOBAL"
world-uuid: "987fcdeb-51a2-43d7-9876-ba0987654321"
world-name: "world"
x: 0.5
y: 64.0
z: 0.5
yaw: 180.0
pitch: 0.0
creator-uuid: "123e4567-e89b-12d3-a456-426614174000"
creator-name: "Subham"
created-at: 1718000000000
last-modified: 1718000000000
priority: 0
group-rank-id: ""
```

---

## 5. Spawn Protection & Void Rescue

- **Spawn Protection**: Lightweight, radius-based protection against block breaking, block placing, PvP combat, and interaction near configured spawn points. Can be bypassed with `serveros.spawn.protection.bypass`.
- **Void Rescue**: Catches players falling below `y-threshold` (-64) in configured worlds, cancels velocity, resets fall distance to 0, and teleports them to safety with an automatic 3-second debounce cooldown. (Disabled by default).

---

## 6. Permissions

| Node | Default | Description |
|---|---|---|
| `serveros.spawn.use` | `true` | Allows teleporting to spawn via `/spawn` and `/firstspawn`. |
| `serveros.spawn.info` | `true` | Allows viewing spawn info via `/spawn info` GUI. |
| `serveros.spawn.gui` | `op` | Allows opening the administrative `/spawn gui` menu. |
| `serveros.spawn.set` | `op` | Allows setting spawn points (`/setspawn`, `/spawn set`). |
| `serveros.spawn.reset` | `op` | Allows deleting spawn points (`/delspawn`, `/spawn reset`). |
| `serveros.spawn.reload` | `op` | Allows reloading spawn module configuration and caches. |
| `serveros.spawn.teleport.bypass-warmup` | `false` | Bypasses the spawn teleport warmup countdown. |
| `serveros.spawn.teleport.bypass-cooldown` | `false` | Bypasses the spawn teleport arrival cooldown. |
| `serveros.spawn.protection.bypass` | `op` | Bypasses spawn radius build/place/PvP restrictions. |
| `serveros.spawn.admin` | `op` | Full administrative control over all spawn features. |
