# Command Reference

---

## 1. Master Administration Command: `/serveros`

Aliases: `/sos`
Permission: `serveros.admin`

| Subcommand | Aliases | Permission | Description |
|---|---|---|---|
| `/serveros help` | `?` | `serveros.admin` | Displays the list of administrative commands. |
| `/serveros reload` | `rl` | `serveros.reload` | Reloads configurations and module settings. |
| `/serveros version` | `v`, `ver` | `serveros.info` | Displays version and platform details. |
| `/serveros modules` | `mods` | `serveros.modules.manage` | Displays all registered modules and their active states. |
| `/serveros info` | `diag` | `serveros.info` | Displays complete diagnostic summary. |
| `/serveros debug` | — | `serveros.debug` | Toggles verbose diagnostic logging in console. |

---

## 2. Homes Commands (Phase 1)

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/homes [player]` | `homelist`, `listhomes` | `serveros.homes.list` | Opens the paginated Homes GUI (or admin target view). |
| `/home [name]` | — | `serveros.homes.teleport` | Teleports to the named home or opens GUI if no name given. |
| `/home <player> <name>` | — | `serveros.homes.admin.teleport` | Admin teleport to another player's home. |
| `/sethome [name]` | — | `serveros.homes.sethome` | Sets a home at current location (or starts chat prompt if omitted). |
| `/sethome <player> <name>`| — | `serveros.homes.admin.set` | Admin sets a home for another player. |
| `/delhome [name]` | `deletehome`, `remhome` | `serveros.homes.delete` | Deletes a personal home (or opens deletion menu). |
| `/delhome <player> <name>`| — | `serveros.homes.admin.delete` | Admin deletes a home for another player. |
| `/homeinfo <name> [player]`| `hinfo` | `serveros.homes.info` | Displays full metadata, coordinates, and safety status of a home. |

---

## 3. TPA Commands (Phase 2)

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/tpa [player]` | `teleportask` | `serveros.tpa.send` | Requests to teleport to target player (or opens player selector GUI). |
| `/tpahere [player]` | `teleportaskhere` | `serveros.tpa.here` | Requests target player to teleport to you (or opens player selector GUI). |
| `/tpaccept [player]` | `tpyes` | `serveros.tpa.accept` | Accepts pending teleport request (or opens incoming requests GUI if multiple). |
| `/tpdeny [player]` | `tpno` | `serveros.tpa.deny` | Denies pending teleport request (or opens incoming requests GUI if multiple). |
| `/tpcancel [player]` | `tpabort` | `serveros.tpa.cancel` | Cancels outgoing request/warmup (or opens outgoing requests GUI if multiple). |
| `/tptoggle` | `tpatoggle` | `serveros.tpa.toggle` | Toggles whether you accept incoming teleport requests. |
