# Tablist Module Documentation

The **Tablist Module** (`net.serveros.modules.tablist`) provides a highly performant, customizable, and GUI-administered player list and tab formatting system for ServerOS.

---

## 1. Architecture & Core Principles

### Pure Paper 26.2 Player List Order API
- **Zero Scoreboard Dependencies**: Tablist sorting is implemented purely through Paper 26.2's `player.setPlayerListOrder(int)` API.
- **Scoreboard Decoupling**: The Tablist module never reads, creates, mutates, or deletes Scoreboard Teams or Objectives, ensuring 100% isolation for the upcoming Phase 9 Scoreboard module.
- **Deterministic Mathematical Ordering**: `TablistOrderCalculator` converts rank weights, sorting modes, and staff status into positive 32-bit integers ($[0, 2^{31}-1]$) with alphabetical username tie-breaking.

### Adventure 5 Native Rendering
- Multi-line headers and footers rendered using Adventure `Component` and MiniMessage templates.
- Individual player tab display names formatted with rank prefixes, suffixes, staff badges, vanity indicators, and ping.

---

## 2. Sorting Modes (`TabSortMode`)

| Mode | Sort Logic | Order Integer Range |
|---|---|---|
| `RANK_DESCENDING` (Default) | Higher rank weight appears first; ties broken alphabetically | $[0, 1\,000\,054\,871]$ |
| `RANK_ASCENDING` | Lower rank weight appears first; ties broken alphabetically | $[0, 1\,000\,054\,871]$ |
| `STAFF_FIRST` | Staff members pinned to top ($[0, 500\,054\,871]$), then regular players ($[1\,000\,000\,000, 1\,500\,054\,871]$) | $[0, 1\,500\,054\,871]$ |
| `ALPHABETICAL` | Pure alphabetical username order | $[0, 79\,235\,168]$ |

---

## 3. Vanish Integration (`VanishService`)

- **Full Privacy**: Vanished staff members are hidden from ordinary players (`viewer.hidePlayer(...)`), automatically removing them from client tablists.
- **Dynamic `<visible_players>`**: The `<visible_players>` placeholder calculates visible player count dynamically for each viewer, preventing headcount leaks.
- **Staff Badges**: Viewers holding `serveros.staff.vanish.see` with $\text{viewerAuthority} \ge \text{targetAuthority}$ see vanished staff members with a configurable `[V]` indicator.

---

## 4. Placeholders Reference

| Placeholder | Scope | Description |
|---|---|---|
| `<player>` | Per-Player | Player username |
| `<display_name>` | Per-Player | Player display name / nickname |
| `<rank>` | Per-Player | Resolved primary rank display name |
| `<rank_prefix>` | Per-Player | MiniMessage rank prefix |
| `<rank_suffix>` | Per-Player | MiniMessage rank suffix |
| `<rank_weight>` | Per-Player | Integer rank weight |
| `<ping>` | Per-Player | Connection round-trip latency in ms |
| `<world>` / `<world_name>` | Per-Player | Current world name |
| `<online_players>` | Global | Total connected player count |
| `<visible_players>` | Per-Viewer | Player count visible to the specific viewer |
| `<max_players>` | Global | Server maximum player capacity |
| `<server_tps>` | Global | 1-minute rolling average TPS (e.g. `20.00`) |

---

## 5. GUI & Commands Reference

### GUI Administration (`TablistSettingsGui` - 36 slots)
Accessible via `/tablist` or `/serveros tablist`:
- Header & footer toggles
- Sorting mode selector
- Ping in names toggle
- Staff indicator toggle
- Animation toggle
- Live tablist preview button

### Commands
| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/tablist` | `tab` | `serveros.tablist.use` | Opens the Tablist Settings GUI |
| `/tablist reload` | | `serveros.tablist.admin` | Reloads `modules/tablist.yml` and refreshes all players |
| `/tablist preview` | | `serveros.tablist.preview` | Pushes a formatted preview to sender |
| `/tablist debug` | | `serveros.tablist.admin` | Shows active tablist runtime metrics |
