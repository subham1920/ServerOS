# Homes Module

The Homes module provides a GUI-first personal teleportation and home management platform.

---

## 1. Overview & User Experience

- **Primary Interface**: The `/homes` command opens a rich, interactive 54-slot GUI displaying all set homes with live status indicators, coordinates, creation dates, and action controls.
- **Ordered Asynchronous Persistence**: All mutations (`sethome`, `deletehome`, updates) are queued per player UUID in sequential asynchronous pipelines, preventing race conditions or disk bottlenecks.
- **Safety Checks**: Validates destination collision clearance, void bounds, lava, fire, and solid block suffocation before teleporting without modifying saved coordinates.
- **Cross-World Preservation**: Stable UUID tracking across worlds. If a world is unloaded or deleted, the home is flagged as `WORLD_UNAVAILABLE` but preserved until the world is restored.

---

## 2. Storage Schema

Homes are saved per player UUID in `data/homes/<player-uuid>.yml` (or JSON):

```yaml
homes:
  base:
    name: "Base"
    worldUuid: "123e4567-e89b-12d3-a456-426614174000"
    worldName: "world"
    x: 100.5
    y: 64.0
    z: -250.25
    yaw: 90.0
    pitch: 0.0
    createdAt: 1718000000000
```

---

## 3. Configuration (`modules/homes.yml`)

```yaml
homes:
  default-limit: 5
  max-name-length: 32
  teleport-delay-seconds: 5
  cancel-on-movement: true
  movement-threshold: 0.1
  unsafe-location-check:
    enabled: true
    check-lava: true
    check-fire: true
    check-suffocation: true
    check-void: true
  gui:
    enabled: true
    rows: 6
```

---

## 4. Permissions

| Permission | Description | Default |
|---|---|---|
| `serveros.homes.use` | Base permission for player home commands. | `true` |
| `serveros.homes.teleport` | Allows teleporting to personal homes. | `true` |
| `serveros.homes.sethome` | Allows setting personal homes. | `true` |
| `serveros.homes.delete` | Allows deleting personal homes. | `true` |
| `serveros.homes.list` | Allows opening the homes GUI. | `true` |
| `serveros.homes.info` | Allows viewing detailed home metadata. | `true` |
| `serveros.homes.teleport.bypass-warmup` | Bypasses the teleport warmup countdown. | `false` |
| `serveros.homes.limit.<N>` | Grants maximum of N homes (1, 2, 3, 5, 10, 20, 50, 100). | `false` |
| `serveros.homes.unlimited` | Grants unlimited homes. | `false` |
| `serveros.homes.admin.view` | Admin view of other players' homes. | `op` |
| `serveros.homes.admin.teleport` | Admin teleport to other players' homes. | `op` |
| `serveros.homes.admin.set` | Admin set home for another player. | `op` |
| `serveros.homes.admin.delete` | Admin delete home for another player. | `op` |
