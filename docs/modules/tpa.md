# TPA Module

The TPA module provides a production-grade, concurrency-safe, GUI-first teleport request system for player-to-player teleportation.

---

## 1. Overview & Semantics

- **/tpa [player]**: Sender requests to teleport **to the target player**.
  - Without arguments: opens `TpaPlayerSelectionGui` to select an online target player.
- **/tpahere [player]**: Sender requests the target player to teleport **to the sender**.
  - Without arguments: opens `TpaPlayerSelectionGui` to select an online player.
- **/tpaccept [player]**: Accepts a pending request.
  - If exactly 1 incoming request exists, accepts directly.
  - If multiple incoming requests exist, opens `TpaIncomingRequestsGui`.
- **/tpdeny [player]**: Denies a pending request.
  - If exactly 1 incoming request exists, denies directly.
  - If multiple incoming requests exist, opens `TpaIncomingRequestsGui`.
- **/tpcancel [player]**: Cancels an outgoing request or active warmup.
  - If exactly 1 outgoing request exists, cancels directly.
  - If multiple outgoing requests exist, opens `TpaOutgoingRequestsGui`.
- **/tptoggle**: Toggles whether the player accepts incoming TPA requests. Persisted asynchronously across restarts.

---

## 2. Request Lifecycle & Concurrency

Requests follow an atomic state machine (`PENDING` -> `ACCEPTED`, `DENIED`, `CANCELLED`, `EXPIRED`):

```
          ┌─────────────► ACCEPTED ───► Teleport Warmup ───► Teleport / Cooldown
          │
PENDING ──┼─────────────► DENIED
          │
          ├─────────────► CANCELLED
          │
          └─────────────► EXPIRED (1s periodic scheduler)
```

- **Atomic CAS Transitions**: All state changes use `AtomicReference<TpaState>.compareAndSet(PENDING, ...)`, ensuring only 1 thread wins race conditions (e.g. simultaneous accept/deny/expire).
- **In-Memory Request Model**: Temporary requests are held in memory only and never write unnecessary database rows.
- **Persistent Preferences**: Player toggle states are stored via `StorageService` under category `"preferences"` (`data/preferences/<uuid>.yml`).

---

## 3. Teleport Warmup & Safety

- **Warmup**: Configurable countdown (default 5s) with live countdown notifications. Bypassed by `serveros.tpa.bypass-warmup`.
- **Movement**: Positional displacement comparison ($\Delta x^2 + \Delta y^2 + \Delta z^2 > \text{threshold}^2$) ignoring yaw/pitch head rotations.
- **Damage**: Taking damage cancels active warmups.
- **Safety Clearance**: Verifies destination feet clearance, head clearance, ground solidity, world boundaries, and detects lava/fire hazards via `LocationService`.
- **Cooldown**: Configurable cooldown (default 30s) applied to the player who actually teleports.

---

## 4. Configuration (`modules/tpa.yml`)

```yaml
tpa:
  request-expiration-seconds: 120
  teleport-delay-seconds: 5
  request-cooldown-seconds: 5.0
  cooldown-seconds: 30.0
  cancel-on-movement: true
  movement-threshold: 0.1
  cancel-on-damage: true
  gui:
    enabled: true
  notifications:
    sounds:
      request-received:
        enabled: true
        sound: "ENTITY_EXPERIENCE_ORB_PICKUP"
      accepted:
        enabled: true
        sound: "BLOCK_NOTE_BLOCK_BELL"
      denied:
        enabled: true
        sound: "ENTITY_VILLAGER_NO"
      expired:
        enabled: true
        sound: "BLOCK_DISPENSER_FAIL"
      cancelled:
        enabled: true
        sound: "UI_BUTTON_CLICK"
```

---

## 5. Permissions

| Permission | Description | Default |
|---|---|---|
| `serveros.tpa.use` | Base permission for TPA commands. | `true` |
| `serveros.tpa.send` | Allows sending `/tpa` requests. | `true` |
| `serveros.tpa.here` | Allows sending `/tpahere` requests. | `true` |
| `serveros.tpa.accept` | Allows accepting incoming requests (`/tpaccept`). | `true` |
| `serveros.tpa.deny` | Allows denying incoming requests (`/tpdeny`). | `true` |
| `serveros.tpa.cancel` | Allows cancelling outgoing requests (`/tpcancel`). | `true` |
| `serveros.tpa.toggle` | Allows toggling incoming requests (`/tptoggle`). | `true` |
| `serveros.tpa.bypass-warmup` | Bypasses the teleport countdown delay. | `false` |
| `serveros.tpa.bypass-cooldown` | Bypasses spam and teleport arrival cooldowns. | `false` |
| `serveros.tpa.bypass-toggle` | Allows sending requests to players who disabled TPA. | `op` |
| `serveros.tpa.admin` | Administrative access for TPA management. | `op` |
