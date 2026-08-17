# ServerOS — Chat Module

## 1. Overview
The **Chat Module** (`net.serveros.modules.chat`) provides a production-grade, highly configurable, GUI-aware chat management platform for Minecraft servers running Paper 26.2 (Java 25). It is built around a deterministic `ChatPipeline` and modern Paper 26.2 `AsyncChatEvent` + `ChatRenderer` APIs, delivering rich Adventure Component formatting, rank prefixes/suffixes, interactive display names, punctuation-safe mentions (`@Player`), safe MiniMessage formatting permissions, anti-spam flood protection, proximity/local chat channels, and player ignore lists.

---

## 2. Key Architecture & Features

### 2.1 Deterministic Chat Pipeline (`ChatPipeline`)
Incoming chat packets pass through a single, deterministic pipeline:
```
AsyncChatEvent
    ↓
[Stage 1: Freeze Check] ──────────► Phase 4 PlayerFreezeService (Cancels if frozen)
    ↓
[Stage 2: Mute Check] ────────────► Phase 4 PunishmentService (Cancels if muted)
    ↓
[Stage 3: Staff Chat Routing] ────► Phase 6 StaffChatService (Routes to StaffChat if toggled)
    ↓
[Stage 4: Anti-Spam & Caps] ──────► Cooldown, repeated text check, and Caps policy (BLOCK/WARN/ALLOW)
    ↓
[Stage 5: Input Sanitization] ────► Escape raw text or filter through strict MiniMessage tag whitelist
    ↓
[Stage 6: Viewer Filtering] ──────► Single-pass: Local Proximity, Ignore Lists, Vanish Privacy, and Spy Injection
    ↓
[Stage 7: ChatRenderer] ──────────► Assign viewer-aware ChatRenderer (Interactive Names, Mention Highlights, [SPY])
```

### 2.2 Signed Chat & Semantic Message Preservation
- Visual decorations (prefixes, suffixes, interactive hover stats, click suggestions, channel badges) are applied inside `ChatRenderer`.
- The player-authored message is **never** mutated merely for decoration, preserving signed chat semantics where applicable.
- `event.message(Component)` is modified **only** when sanitizing raw input (escaping unauthorized MiniMessage tags for players lacking color/format permissions) or applying `@Player` highlights.

### 2.3 Viewer-Aware ChatRenderer
- Implements `ChatRenderer.render(Player source, Component sourceDisplayName, Component message, Audience viewer)`.
- Renders personalized output per viewer:
  - Mention highlights (`<yellow>@Player</yellow>`).
  - Interactive hover metadata: Rank, World, Ping.
  - Interactive click actions: `/msg <player>`.
  - Moderation spy indicators (`[SPY]`) for authorized staff receiving out-of-range local messages.

### 2.4 Punctuation-Safe Mentions (`MentionService`)
- Tokenizes messages and discovers mentions while stripping surrounding punctuation (`@Steve,`, `(@Steve)!`, `@Steve?`).
- Resolves online players case-insensitively.
- Vanished staff are hidden from mentions unless the sender has `serveros.staff.vanish.see`.
- Dispatches sound chimes (`BLOCK_NOTE_BLOCK_BELL`) and action bars (`<yellow><sender> mentioned you in chat!</yellow>`) safely on the main server thread.

### 2.5 Strict MiniMessage Tag Sanitization
- Ordinary players have raw tags escaped via `MiniMessage.escapeTags(raw)`.
- Players with `serveros.chat.color` or `serveros.chat.format` are filtered through a strict whitelist that strips dangerous interactive tags (`click:run_command`, `hover`, `insertion`, `keybind`, `translatable`).

### 2.6 Anti-Spam & Caps Protection
- Enforces message rate-limit cooldowns (default: 1000ms).
- Blocks identical repeated messages within a 10-second window.
- Configurable Caps Policy (`anti-spam.caps.action`):
  - `BLOCK`: Cancels the message and notifies the sender.
  - `WARN`: Sends a warning notification to the sender.
  - `ALLOW`: Preserves the message text unaltered.

### 2.7 Ignore System (`/ignore`, `/unignore`, `/ignorelist`)
- Players can ignore public and local chat messages from other players.
- Staff chat, broadcasts, and administrative warnings bypass ignore lists.
- Persisted asynchronously in `ChatPreferences` via `StorageService`.

### 2.8 Chat Channels & Local Proximity
- `GLOBAL`: Server-wide public chat.
- `LOCAL`: Proximity-based chat within a configurable radius (default: 100 blocks) using squared-distance checks.
- Staff with `serveros.chat.spy` observe out-of-range local messages with a `[SPY]` prefix.

---

## 3. Configuration Reference (`modules/chat.yml`)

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

---

## 4. Commands & Permissions

### Commands
- `/chat` or `/chat gui`: Opens the 36-slot `ChatSettingsGui`.
- `/chat reload`: Hot-reloads `modules/chat.yml`.
- `/chat clear`: Clears chat history for all non-staff players.
- `/channel [global|local]` or `/ch`: Switches or views active chat channel.
- `/global [message]` or `/g`: Sends a message to Global chat or switches active channel.
- `/local [message]` or `/l`: Sends a message to Local proximity chat or switches active channel.
- `/ignore <player>`: Ignores a player's public chat.
- `/unignore <player>`: Unignores a player.
- `/ignorelist`: Displays your active list of ignored players.

### Permissions
- `serveros.chat.use` (default: true)
- `serveros.chat.color` (default: op)
- `serveros.chat.format` (default: op)
- `serveros.chat.format.all` (default: op)
- `serveros.chat.mentions` (default: true)
- `serveros.chat.ignore` (default: true)
- `serveros.chat.local` (default: true)
- `serveros.chat.spy` (default: op)
- `serveros.chat.spam.bypass` (default: op)
- `serveros.chat.admin` (default: op)
- `serveros.chat.all` (default: op)
