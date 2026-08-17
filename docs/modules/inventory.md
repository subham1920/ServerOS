# Inventory Viewer & Offline Inventory Module Documentation

The **Inventory Viewer Module** (`net.serveros.modules.inventory`) provides an administrative GUI-first player inventory inspection and editing suite for ServerOS.

---

## 1. Authoritative Inventory Model

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                          ONLINE PLAYER STATE                                │
├─────────────────────────────────────────────────────────────────────────────┤
│  Authoritative Source: Live PlayerInventory & Player#getEnderChest()        │
│  Administrative View:  Direct main-thread reflection & bi-directional sync  │
│  Administrative Edit:  Live mutation on main server thread                  │
└─────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────┐
│                          OFFLINE PLAYER STATE                               │
├─────────────────────────────────────────────────────────────────────────────┤
│  Authoritative Source: Minecraft server playerdata/<uuid>.dat               │
│  ServerOS Snapshot:   Cached inspection data (with timestamp & version)     │
│  ServerOS Edit Model:  Slot-level queued operations validated upon join     │
│  Legacy Fallback:      Strictly READ-ONLY GZIP/NBT inspection               │
└─────────────────────────────────────────────────────────────────────────────┘
```

1. **Online Authority**: The player's live `PlayerInventory` and `EnderChest` are authoritative. Edits execute directly on the main thread and update in-game items in real time.
2. **Offline Authority**: The server's `playerdata/<uuid>.dat` remains authoritative. Snapshots captured on `PlayerQuitEvent` are treated as *cached inspection data* with recorded timestamp and version.
3. **Conflict-Safe Slot-Level Offline Editing**: Offline modifications are queued as slot-level `PendingInventoryUpdate` records. When the player connects (`PlayerJoinEvent`), ServerOS validates the live slot against the expected state, applies non-conflicting modifications, and safely rejects stale/conflicted operations without data loss.

---

## 2. Command Reference

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/invsee [player]` | `/inventory`, `/inv` | `serveros.inventory.view` | Opens the 54-slot Inventory Viewer (or player picker GUI). |
| `/endersee [player]` | `/enderchest`, `/ecsee`, `/echest` | `serveros.inventory.ender.view` | Opens the 36-slot Ender Chest Viewer (or player picker GUI). |
| `/offinv [player]` | `/offlineinv`, `/offsee` | `serveros.inventory.offline.view` | Opens the offline/online inventory viewer for a player. |

---

## 3. Permissions Matrix

| Permission Node | Default | Description |
|---|---|---|
| `serveros.inventory.use` | `true` | Allows viewing own inventory diagnostics. |
| `serveros.inventory.view` | `op` | Allows viewing online player main inventory (read-only). |
| `serveros.inventory.edit` | `op` | Allows modifying online player main inventory. |
| `serveros.inventory.take` | `op` | Allows taking items from player inventory into staff inventory. |
| `serveros.inventory.place` | `op` | Allows placing items from staff inventory into player inventory. |
| `serveros.inventory.clear` | `op` | Allows clearing a player's inventory via GUI. |
| `serveros.inventory.armor.view` | `op` | Allows viewing equipped armor. |
| `serveros.inventory.armor.edit` | `op` | Allows modifying equipped armor. |
| `serveros.inventory.offhand.view` | `op` | Allows viewing offhand item. |
| `serveros.inventory.offhand.edit` | `op` | Allows modifying offhand item. |
| `serveros.inventory.ender.view` | `op` | Allows viewing Ender Chest contents. |
| `serveros.inventory.ender.edit` | `op` | Allows modifying Ender Chest contents. |
| `serveros.inventory.offline.view`| `op` | Allows viewing offline player inventory & ender chest. |
| `serveros.inventory.offline.edit`| `op` | Allows queuing slot-level offline modifications. |
| `serveros.inventory.history` | `op` | Allows viewing inventory audit logs. |
| `serveros.inventory.admin` | `op` | Master administration permission for all inventory operations. |

---

## 4. Configuration (`modules/inventory.yml`)

```yaml
inventory:
  enabled: true
  security:
    allow-cursor-pickup: true
    prevent-shift-click: true
    prevent-number-keys: true
    prevent-dragging: true
    safe-cursor-drop-on-close: true
  offline:
    cache-on-quit: true
    validate-conflict-on-join: true
    enable-legacy-dat-fallback: true
  audit:
    enabled: true
    max-records-per-player: 100
    retention-days: 30
```
