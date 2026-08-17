# Configuration Guide

ServerOS uses a modular YAML configuration architecture located in `plugins/ServerOS/`.

---

## 1. Core Configuration Files

### `config.yml`
Controls global plugin settings, storage engine, and telemetry:
```yaml
serveros:
  debug: false                  # Enable verbose diagnostic logs
  storage:
    type: yaml                  # Storage type: yaml, json
    data-folder: "data"         # Directory for data files
  metrics:
    enabled: true               # bStats anonymous telemetry
  locale: "en"
```

### `messages.yml`
Configures language strings using Adventure MiniMessage tags:
```yaml
prefix: "<dark_gray>[<gradient:#00c6ff:#0072ff><bold>ServerOS</bold></gradient>]</dark_gray> "
```

### `modules.yml`
Allows administrators to toggle any module on or off independently:
```yaml
modules:
  homes:
    enabled: true
  tpa:
    enabled: true
  warps:
    enabled: true
```

---

## 2. Module Configurations

### `modules/homes.yml`
Controls the Homes module:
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

### `modules/tpa.yml`
Controls the TPA module:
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

### `modules/warps.yml`
Controls the Warps module:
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
  notifications:
    sounds:
      teleport-started:
        enabled: true
        sound: "ENTITY_EXPERIENCE_ORB_PICKUP"
      teleport-success:
        enabled: true
        sound: "ENTITY_PLAYER_TELEPORT"
      teleport-cancelled:
        enabled: true
        sound: "UI_BUTTON_CLICK"
      warp-created:
        enabled: true
        sound: "BLOCK_NOTE_BLOCK_BELL"
      warp-deleted:
        enabled: true
        sound: "BLOCK_DISPENSER_FAIL"
      unsafe-destination:
        enabled: true
        sound: "ENTITY_VILLAGER_NO"
```

---

## 3. Hot Reloading

Run `/serveros reload` to hot-reload all configuration files and notify active modules.
