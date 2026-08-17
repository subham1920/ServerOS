# Warps Module

The Warps module provides a production-grade, GUI-first warp management platform featuring access-controlled locations, destination hazard checking, and asynchronous persistence.

---

## 1. Overview & Workflows

- **/warp [name]**: Teleports to the specified warp, or opens `WarpsGui` if no argument is provided.
- **/warps**: Opens the main paginated `WarpsGui`.
- **/setwarp [name]**: Creates a warp at current position, or starts interactive chat-based creation if no argument is given.
- **/delwarp [name]**: Deletes a warp with confirmation modal, or opens `WarpsGui` if no argument is given.
- **/warpinfo <name>**: Displays detailed warp coordinates, access mode, world status, and safety assessment.

---

## 2. Access Control Types

| Mode | Description | Requirements |
|---|---|---|
| `PUBLIC` | Open to all players. | `serveros.warps.use` |
| `PERMISSION_RESTRICTED` | Restricted to authorized ranks or users. | `serveros.warps.warp.<name>` or custom configured node |
| `ADMIN_ONLY` | Hidden/restricted to server staff. | `serveros.warps.admin` |

---

## 3. Storage Schema

Warps are stored individually under category `"warps"` as `data/warps/<normalizedName>.yml`:

```yaml
warpId: "550e8400-e29b-41d4-a716-446655440000"
creatorUuid: "123e4567-e89b-12d3-a456-426614174000"
creatorName: "Subham"
name: "Shopping District"
description: "The main player marketplace."
icon: "EMERALD"
worldUuid: "987fcdeb-51a2-43d7-9876-ba0987654321"
worldName: "world"
x: 150.5
y: 64.0
z: -300.25
yaw: 90.0
pitch: 0.0
createdAt: 1718000000000
lastModified: 1718000000000
accessType: "PUBLIC"
customPermission: null
```

---

## 4. World Invalidation & Safety

- **Authoritative Identity**: The `worldUuid` is authoritative.
- **Missing / Unloaded Worlds**: If a custom dimension plugin unloads a world, the warp is preserved in storage, displayed with a `BARRIER` icon and marked `WORLD_UNAVAILABLE`. Teleportation is blocked until the world is restored.
- **Safety Checks**: Pre-validates destination feet clearance, head clearance, ground solidity, world boundaries, and detects lava/fire hazards via core `LocationService`.

---

## 5. Configuration (`modules/warps.yml`)

```yaml
warps:
  default-limit: 10
  max-name-length: 32
  teleport-delay-seconds: 5
  cancel-on-movement: true
  movement-threshold: 0.1
  cancel-on-damage: true
  cooldown-seconds: 0.0
  gui:
    enabled: true
    default-icon: "ENDER_PEARL"
```

---

## 6. Permissions

| Node | Default | Description |
|---|---|---|
| `serveros.warps.use` | `true` | Base permission to view and use public warps. |
| `serveros.warps.teleport` | `true` | Allows teleporting to accessible warps. |
| `serveros.warps.list` | `true` | Allows opening the graphical warps menu. |
| `serveros.warps.info` | `true` | Allows viewing warp metadata. |
| `serveros.warps.create` | `op` | Allows creating new warps. |
| `serveros.warps.delete` | `op` | Allows deleting warps. |
| `serveros.warps.edit` | `op` | Allows editing warp properties in the GUI. |
| `serveros.warps.teleport.bypass-warmup` | `false` | Bypasses the warp teleport warmup countdown. |
| `serveros.warps.teleport.bypass-cooldown` | `false` | Bypasses warp arrival cooldowns. |
| `serveros.warps.limit.<N>` | `false` | Grants maximum creation of N warps (1..100). |
| `serveros.warps.unlimited` | `false` | Grants unlimited warp creation. |
| `serveros.warps.admin` | `op` | Full administrative control over all warps. |
| `serveros.warps.warp.<name>` | `false` | Access permission for permission-restricted warps. |
