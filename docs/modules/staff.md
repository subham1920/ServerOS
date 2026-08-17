# Staff Mode Module

The **Staff Mode Module** (`net.serveros.modules.staff`) provides a comprehensive, GUI-first administrative operating suite for moderators and server administrators.

---

## 1. Overview & Architecture

Staff Mode is designed as an orchestration layer above ServerOS core and feature modules. It transitions authorized staff members into an administrative mode while preserving exact survival state:

```
Staff Mode Ecosystem
├── State Machine: DISABLED ⇆ ENABLING ⇆ ENABLED ⇆ DISABLING / RECOVERING
├── Atomic Session Persistence (StorageService: data/staff-sessions/<uuid>.yml)
├── Session-Scoped PDC Staff Hotbar (Slots 0..8)
├── Four-Layer Vanish Subsystem (Visibility, Interaction, Environmental, Notification)
├── First-Person Spectator Subsystem (Camera target locking, safe dismount)
├── Private Staff Chat Channel (/sc, /staffchat)
└── Subscription-Based Real-Time Alert Engine
```

---

## 2. Atomic Entry & Inventory Safety

To prevent item duplication, loss, or corruption, Staff Mode guarantees:
1. **Pre-Replacement Persistence**: Survival inventory (main items, armor, offhand serialized as Paper 26.2 NBT byte arrays), gamemode, health, food, saturation, exp, level, flight state, fire ticks, and coordinates are captured in an immutable `StaffSession` and persisted to storage *before* the inventory is modified.
2. **Crash & Disconnect Durability**: On player rejoin or server startup, `StaffModeService.handlePlayerJoinRecovery()` detects any unfinalized staff session, strips session tools, and restores survival inventory without data loss.
3. **Session-Scoped Tool Ownership**: All staff tools are stamped with `session_uuid`, `staff_uuid`, and `tool_type` in the item's `PersistentDataContainer` (PDC). On exit, only items matching the active `session_uuid` are removed.

---

## 3. Staff Hotbar Toolset

| Slot | Tool | Action | Permission |
|:---:|---|---|---|
| **0** | **Player Browser** (`COMPASS`) | Left/Right Click: Opens player browser / profile inspector | `serveros.staff.players` |
| **1** | **Teleport Tools** (`FEATHER`) | Left Click: Safe forward raycast teleport; Right Click: Teleport Hub | `serveros.staff.teleport` |
| **2** | **Inspect Inventory** (`BOOK`) | Right Click Entity: Opens target `InventoryViewerGui`; Air: Picker | `serveros.staff.inventory` |
| **3** | **Freeze Tool** (`PACKED_ICE`) | Right Click Entity: Toggles `PlayerFreezeService` freeze state | `serveros.staff.freeze` |
| **4** | **Random Teleport** (`CLOCK`) | Left/Right Click: Teleports to a random eligible survival player | `serveros.staff.teleport.random` |
| **5** | **Spectate Tool** (`ENDER_EYE`) | Right Click Entity: Spectates target camera; Left / Shift: Dismounts | `serveros.staff.spectate` |
| **6** | **Staff Chat Toggle** (`PAPER`) | Left/Right Click: Toggles active staff chat routing | `serveros.staff.chat` |
| **7** | **Command Center** (`REDSTONE_TORCH`) | Left/Right Click: Opens 54-slot `StaffModeGui` | `serveros.staff.use` |
| **8** | **Exit Staff Mode** (`BARRIER`) | Left/Right Click: Cleanly exits Staff Mode and restores inventory | `serveros.staff.mode` |

---

## 4. Vanish Subsystem

- **Visibility Hierarchy**: Enforces $\text{viewerAuthority} \ge \text{vanishedPlayerAuthority}$ and requires `serveros.staff.vanish.see`.
- **Interaction Locks**: Cancels item pickups (`EntityPickupItemEvent`), incoming and outgoing damage (`EntityDamageEvent`), and mob targeting (`EntityTargetLivingEntityEvent`).
- **Silent Chests**: Suppresses chest opening audio and animation for vanished staff.
- **Stealth Broadcasts**: Suppresses public join/quit broadcast messages while vanished.

---

## 5. Commands & Permissions

- `/staff` (`/staffmode`, `/sm`): Opens the command center GUI or toggles mode.
- `/vanish [player]` (`/v`): Toggles vanish state.
- `/staffchat [message]` (`/sc`): Broadcasts to staff channel or toggles staff chat mode.
- `/spectate [player]` (`/spec`): Spectates a target player's camera.
- `/stafftools` (`/stools`): Re-equips staff hotbar tools.
