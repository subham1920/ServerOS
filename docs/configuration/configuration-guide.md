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
  player-management:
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

### `modules/player-management.yml`
Controls Player Management, Moderation, and Freeze settings:
```yaml
player-management:
  warnings:
    auto-punish:
      enabled: true
      thresholds:
        3:
          action: "MUTE"
          duration: "1h"
          reason: "Exceeded 3 warning threshold"
        5:
          action: "BAN"
          duration: "1d"
          reason: "Exceeded 5 warning threshold"

  preset-reasons:
    - "Spamming in public chat"
    - "Harassment or inappropriate behavior"
    - "Cheating, X-Ray, or Unfair Advantage"
    - "Griefing or unauthorized modifications"
    - "Exploiting bugs or glitches"

  freeze:
    allow-head-rotation: true
    block-commands: true
    allowed-commands:
      - "/helpop"
      - "/msg"
      - "/r"
      - "/reply"
      - "/w"
      - "/tell"

  notifications:
    sounds:
      punish-issued:
        enabled: true
        sound: "ENTITY_ENDER_DRAGON_GROWL"
      punish-revoked:
        enabled: true
        sound: "ENTITY_PLAYER_LEVELUP"
      player-healed:
        enabled: true
        sound: "ENTITY_EXPERIENCE_ORB_PICKUP"
      player-frozen:
        enabled: true
        sound: "BLOCK_GLASS_BREAK"
      utility-toggled:
        enabled: true
        sound: "UI_BUTTON_CLICK"
```

### `modules/inventory.yml`
Controls the Inventory Viewer & Offline Administration module:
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

### `modules/staff.yml`
Controls the Staff Mode & Administrative Suite module:
```yaml
staff:
  enabled: true
  hotbar:
    give-on-entry: true
    allow-drop: false
    allow-modify: false
  vanish:
    auto-vanish-on-entry: true
    silent-containers: true
    prevent-pickup: true
    prevent-damage: true
    suppress-join-quit-messages: true
    see-permission: "serveros.staff.vanish.see"
    allow-equal-authority-visibility: true
  spectate:
    return-to-pre-spectate-location: true
    notify-on-target-disconnect: true
  teleport:
    forward-max-distance: 10
    require-safe-destination: true
  chat:
    format: "<dark_gray>[<red>Staff<dark_gray>] <gold><player><dark_gray>: <white><message>"
  notifications:
    join: true
    quit: true
    freeze: true
    vanish: true
    punishment: true
```

### `modules/ranks.yml`
Controls Ranks and Permissions management:
```yaml
ranks:
  enabled: true
  default-rank: "default"
  hierarchy:
    enforce: true
    bypass-permission: "serveros.ranks.bypass-hierarchy"
  temporary:
    enabled: true
    min-heap-scheduler: true
  gui:
    enabled: true
    page-size: 45
  notifications:
    sounds:
      rank-assigned:
        enabled: true
        sound: "ENTITY_PLAYER_LEVELUP"
        volume: 1.0
        pitch: 1.2
      rank-removed:
        enabled: true
        sound: "BLOCK_NOTE_BLOCK_BASS"
        volume: 1.0
        pitch: 0.8
```

### `modules/tablist.yml`
Controls Player List & Tab formatting:
```yaml
tablist:
  enabled: true
  header:
    enabled: true
    lines:
      - "<gradient:#00c6ff:#0072ff><bold>ServerOS Network</bold></gradient>"
      - "<gray>Welcome back, <yellow><player></yellow>!</gray>"
      - ""
  footer:
    enabled: true
    lines:
      - ""
      - "<gray>Online: <green><visible_players></green><dark_gray>/</dark_gray><white><max_players></white> <dark_gray>•</dark_gray> Ping: <yellow><ping>ms</yellow> <dark_gray>•</dark_gray> TPS: <green><server_tps></green></gray>"
      - "<dark_gray>play.yourserver.net</dark_gray>"
  player-list:
    name-format: "<rank_prefix><display_name><rank_suffix>"
    show-ping: false
    sorting:
      enabled: true
      mode: "RANK_DESCENDING" # RANK_DESCENDING, RANK_ASCENDING, ALPHABETICAL, STAFF_FIRST
  staff:
    indicator:
      enabled: true
      text: "<red>[STAFF]</red> "
  vanished:
    indicator:
      enabled: true
      text: "<gray>[V]</gray> "
```

### 2.9 `modules/scoreboard.yml`

```yaml
scoreboard:
  enabled: true
  ownership:
    mode: "serveros"
    restore-previous: true
    takeover-policy: "YIELD"
  default-template: "default"
  refresh:
    dynamic-ticks: 20
    ping-and-counts-ticks: 100
    balance-ticks: 200
    animation-ticks: 10
  templates:
    default:
      display-name: "Default Survival"
      enabled: true
      priority: 0
      title:
        - "<gradient:#00c6ff:#0072ff><bold>ServerOS Network</bold></gradient>"
      lines:
        - "<gray>Player: <white><player>"
        - "<gray>Rank: <rank_prefix><rank>"
        - "<gray>Balance: <gold>$<balance></gold>"
        - ""
        - "<gray>World: <white><world>"
        - "<gray>Coords: <white><x>, <y>, <z>"
        - ""
        - "<gray>Online: <green><visible_players></green><dark_gray>/</dark_gray><white><max_players></white>"
        - "<gray>Ping: <yellow><ping>ms</yellow> <dark_gray>•</dark_gray> TPS: <green><server_tps></green>"
        - ""
        - "<dark_gray>play.yourserver.net</dark_gray>"
```

### 2.10 `modules/chat.yml`

```yaml
chat:
  enabled: true
  format:
    default: "<rank_prefix><display_name><gray>: <white><message>"
    ranks:
      admin: "<red>[Admin]</red> <display_name><gray>: <white><message>"
      vip: "<gold>[VIP]</gold> <display_name><gray>: <white><message>"
  hover:
    enabled: true
    lines:
      - "<gold><bold><player></bold></gold>"
      - "<gray>Rank: <white><rank></white>"
      - "<gray>World: <white><world></white>"
      - "<gray>Ping: <yellow><ping>ms</yellow>"
      - ""
      - "<dark_gray>Click to send a private message</dark_gray>"
  click:
    suggest-command: "/msg <player> "
  mentions:
    enabled: true
    highlight-format: "<yellow>@<player></yellow>"
    sound:
      enabled: true
      name: "BLOCK_NOTE_BLOCK_BELL"
      volume: 1.0
      pitch: 1.5
    action-bar:
      enabled: true
      text: "<yellow><sender> mentioned you in chat!</yellow>"
  anti-spam:
    enabled: true
    minimum-interval-ms: 1000
    block-repeated: true
    repeated-time-window-seconds: 10
    caps:
      enabled: true
      minimum-length: 6
      threshold-percent: 70
      action: "BLOCK" # BLOCK, WARN, ALLOW
  message:
    max-length: 256
  local:
    enabled: false
    radius: 100.0
    format: "<dark_gray>[<yellow>L</yellow>]</dark_gray> <rank_prefix><display_name><gray>: <white><message>"
  ignore:
    enabled: true
```

### `modules/spawn.yml`
Controls the Spawn Management module:
```yaml
spawn:
  enabled: true
  world-selection:
    mode: "GLOBAL_FIRST" # GLOBAL_FIRST, WORLD_FIRST
    fallback-to-vanilla: true
  teleport:
    delay-seconds: 5
    cancel-on-movement: true
    movement-threshold: 0.1
    cancel-on-damage: true
    cooldown-seconds: 0.0
  first-join:
    enabled: true
    send-welcome-message: true
  join:
    force-spawn-on-join: false
  respawn:
    force-server-spawn: false
    override-bed-spawn: false
    override-anchor-spawn: false
  protection:
    enabled: false
    radius: 16
    prevent-block-break: true
    prevent-block-place: true
    prevent-pvp: true
    prevent-interact: false
  void-protection:
    enabled: false
    y-threshold: -64.0
    play-sound: true
    worlds: []
  admin:
    min-authority: 0
```

### `modules/player-gui.yml`
Controls the centralized Player Hub module:
```yaml
player-gui:
  hub-title: "<gradient:#00c6ff:#0072ff><bold>ServerOS Player Hub</bold></gradient>"
  hub-rows: 5
  disabled-feature-behavior: GRAY_OUT # HIDE, GRAY_OUT
  titles:
    profile: "<gold><bold>My Profile & Vitals</bold></gold>"
    rank-info: "<aqua><bold>Rank & Permission Details</bold></aqua>"
    preferences: "<light_purple><bold>Player Preferences</bold></light_purple>"
    server-info: "<green><bold>Server Information</bold></green>"
    tpa-hub: "<dark_purple><bold>Teleport Requests (TPA)</bold></dark_purple>"
  sounds:
    open-menu: "BLOCK_NOTE_BLOCK_PLING"
    click-button: "UI_BUTTON_CLICK"
    disabled-action: "ENTITY_VILLAGER_NO"
    toggle-preference: "UI_BUTTON_CLICK"
    navigate-back: "ITEM_ARMOR_EQUIP_GENERIC"
```

### `modules/server-utilities.yml`
Controls the server-wide administration and utility services:
```yaml
server-utilities:
  enabled: true

  environment:
    default-weather-duration-seconds: 600
    notify-world-on-change: true

  broadcast:
    prefix: "<dark_gray>[<gradient:#ff512f:#dd2476><bold>ANNOUNCEMENT</bold></gradient>]</dark_gray> "
    sound: "BLOCK_NOTE_BLOCK_CHIME"
    play-sound: true

  maintenance:
    enabled: false
    kick-message: "<red><bold>Server Maintenance</bold></red>\n\n<gray>The server is currently undergoing scheduled maintenance.\nPlease check back later!</gray>\n\n<dark_gray>Reason: <white><reason></white></dark_gray>"
    default-reason: "Scheduled system upgrades"
    persist-across-restart: true

  lifecycle:
    default-restart-delay-seconds: 60
    countdown-broadcast-intervals: [300, 180, 120, 60, 30, 15, 10, 5, 4, 3, 2, 1]
    broadcast-prefix: "<dark_gray>[<gradient:#ff416c:#ff4b2b><bold>RESTART</bold></gradient>]</dark_gray> "
    sound: "BLOCK_NOTE_BLOCK_PLING"

  diagnostics:
    cheap-cache-seconds: 5
    expensive-cache-seconds: 60
```

---

## 3. Hot Reloading

Run `/serveros reload`, `/spawn reload`, or `/menu reload` to hot-reload configuration files and refresh active module states.

