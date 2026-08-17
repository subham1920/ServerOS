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

---

## 4. Warps Commands (Phase 3)

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/warp [name]` | — | `serveros.warps.teleport` | Teleports to the named warp or opens the Warps GUI if no argument is provided. |
| `/warps` | `warplist`, `listwarps` | `serveros.warps.list` | Opens the paginated graphical Warps menu. |
| `/setwarp [name]` | `createwarp` | `serveros.warps.create` | Creates a new warp at current position or opens creation workflow. |
| `/delwarp [name]` | `deletewarp`, `remwarp` | `serveros.warps.delete` | Deletes a warp or opens deletion workflow in GUI. |
| `/warpinfo <name>` | `winfo` | `serveros.warps.info` | Displays detailed metadata and safety status for a warp. |

---

## 5. Player Management Commands (Phase 4)

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/players` | `plist`, `playerlist` | `serveros.players.list` | Opens the paginated Player Browser GUI. |
| `/player [name]` | `pinfo`, `playerinfo` | `serveros.players.use` | Opens player profile diagnostic GUI. |
| `/punish [name]` | `p` | `serveros.players.punish` | Opens interactive punishment wizard. |
| `/ban <player> [reason]` | — | `serveros.players.ban` | Permanently bans a player. |
| `/tempban <player> <duration> [reason]` | `tban` | `serveros.players.tempban` | Temporarily bans a player. |
| `/unban <player/uuid>` | `pardon` | `serveros.players.unban` | Pardons and unbans a player. |
| `/mute <player> [reason]` | — | `serveros.players.mute` | Permanently mutes a player. |
| `/tempmute <player> <duration> [reason]` | `tmute` | `serveros.players.tempmute` | Temporarily mutes a player. |
| `/unmute <player>` | — | `serveros.players.unmute` | Unmutes a muted player. |
| `/kick <player> [reason]` | — | `serveros.players.kick` | Kicks an online player. |
| `/warn <player> [reason]` | — | `serveros.players.warn` | Issues an official warning. |
| `/warnings [player]` | `warns` | `serveros.players.warn` | Views warning history for player. |
| `/history [player]` | `phistory` | `serveros.players.history` | Opens punishment history GUI. |
| `/freeze <player>` | `ss` | `serveros.players.freeze` | Freezes player in place. |
| `/unfreeze <player>` | `unss` | `serveros.players.freeze` | Unfreezes a frozen player. |
| `/heal [player]` | — | `serveros.players.heal` | Restores full health, food, and removes debuffs. |
| `/feed [player]` | `eat` | `serveros.players.feed` | Restores hunger and saturation. |
| `/fly [player]` | — | `serveros.players.fly` | Toggles flight capability. |
| `/god [player]` | `godmode` | `serveros.players.god` | Toggles complete invulnerability. |
| `/speed [walk\|fly] <1-10> [player]` | — | `serveros.players.speed` | Adjusts walking or flying speed (1..10). |

---

## 6. Inventory Commands (Phase 5)

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/invsee [player]` | `inventory`, `inv` | `serveros.inventory.view` | Opens the 54-slot inventory viewer for target (or player picker GUI). |
| `/endersee [player]`| `enderchest`, `ecsee`, `echest` | `serveros.inventory.ender.view` | Opens the 36-slot Ender Chest viewer for target (or player picker GUI). |
| `/offinv [player]` | `offlineinv`, `offsee` | `serveros.inventory.offline.view` | Opens the offline/online inventory viewer for a player. |

---

## 7. Staff Mode Commands

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/staff [toggle\|on\|off]` | `staffmode`, `sm` | `serveros.staff.mode` | Opens the Staff Command Center GUI or toggles Staff Mode. |
| `/vanish [player]` | `v` | `serveros.staff.vanish` | Toggles vanish state for self or target staff member. |
| `/staffchat [msg]` | `sc` | `serveros.staff.chat` | Sends a message to staff channel or toggles active staff chat routing. |
| `/spectate [player]` | `spec` | `serveros.staff.spectate` | Spectates target player first-person camera or exits spectator mode. |
| `/stafftools` | `stools` | `serveros.staff.mode` | Re-equips session-scoped PDC staff hotbar tools. |

---

## 8. Ranks & Permissions Commands

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/ranks [create <id> <weight>]` | `groups` | `serveros.ranks.use` | Opens the 54-slot Ranks GUI or creates a new rank. |
| `/rank [player]` | | `serveros.ranks.view` | Shows rank info or opens the 36-slot PlayerRankGui. |
| `/setrank <player> <rank> [duration]` | | `serveros.ranks.assign` | Assigns a rank to a player permanently or temporarily. |
| `/delrank <player> <rank>` | `removerank` | `serveros.ranks.remove` | Removes a player's assigned rank and resets to default. |
| `/rankinfo <rank>` | `groupinfo` | `serveros.ranks.view` | Displays detailed metadata and permissions for a rank. |
| `/permission <player\|rank> <target> <node> <allow\|deny\|unset>` | `permissions`, `perm`, `perms` | `serveros.ranks.permissions.edit` | Modifies player or rank permission nodes. |
| `/permissions [player]` | | `serveros.ranks.permissions.view` | Opens the 54-slot PermissionInspectorGui. |

---

## 9. Tablist Commands (Phase 8)

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/tablist` | `tab` | `serveros.tablist.use` | Opens the 36-slot Tablist Settings GUI. |
| `/tablist reload` | | `serveros.tablist.admin` | Hot-reloads `modules/tablist.yml` and refreshes all online players. |
| `/tablist preview` | | `serveros.tablist.preview` | Pushes a formatted tablist header and footer preview to the caller. |
| `/tablist debug` | | `serveros.tablist.admin` | Displays internal sorting modes and active tablist metrics. |

---

## 9. Scoreboard Module (`/scoreboard`, `/sb`, `/sidebar`)

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/scoreboard` | `sb`, `sidebar` | `serveros.scoreboard.use` | Opens the 36-slot Scoreboard Settings GUI. |
| `/scoreboard toggle` | `sb toggle` | `serveros.scoreboard.toggle` | Toggles personal sidebar visibility on/off. |
| `/scoreboard reload` | `sb reload` | `serveros.scoreboard.admin` | Hot-reloads `modules/scoreboard.yml` and refreshes all sessions. |
| `/scoreboard preview [tpl]` | `sb preview` | `serveros.scoreboard.preview` | Forces a refresh / preview of the sidebar on self. |
| `/scoreboard debug` | `sb debug` | `serveros.scoreboard.admin` | Dumps session lifecycle states, cached TPS, MSPT, and ownership. |

---

## 10. Chat Module (`/chat`, `/channel`, `/global`, `/local`, `/ignore`, `/unignore`, `/ignorelist`)

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/chat` | | `serveros.chat.use` | Opens the 36-slot Chat Settings GUI. |
| `/chat reload` | | `serveros.chat.admin` | Hot-reloads `modules/chat.yml`. |
| `/chat clear` | | `serveros.chat.admin` | Clears chat history for all non-staff players. |
| `/channel [channel]` | `ch` | `serveros.chat.use` | Switches or displays your active chat channel. |
| `/global [message]` | `g` | `serveros.chat.use` | Sends a message directly to Global chat or switches channel. |
| `/local [message]` | `l` | `serveros.chat.local` | Sends a message directly to Local proximity chat or switches channel. |
| `/ignore <player>` | | `serveros.chat.ignore` | Ignores public chat messages from a specific player. |
| `/unignore <player>` | | `serveros.chat.ignore` | Unignores a previously ignored player. |
| `/ignorelist` | | `serveros.chat.ignore` | Displays your active list of ignored players. |

---

## 11. Spawn Commands (Phase 11)

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/spawn` | — | `serveros.spawn.use` | Teleports to the resolved spawn location. |
| `/spawn info` | — | `serveros.spawn.info` | Opens the 27-slot Spawn Info GUI. |
| `/spawn gui` | `admin` | `serveros.spawn.gui` | Opens the 36-slot Spawn Administration GUI. |
| `/spawn reload` | — | `serveros.spawn.reload` | Hot-reloads spawn configuration and cache. |
| `/spawn set [type] [rank]` | — | `serveros.spawn.set` | Sets a spawn point (global, firstjoin, world, group). |
| `/spawn reset [type] [rank]` | `del`, `delete` | `serveros.spawn.reset` | Deletes a spawn point. |
| `/setspawn [type] [rank]` | — | `serveros.spawn.set` | Direct command to set a spawn point. |
| `/delspawn [type] [rank]` | `resetspawn` | `serveros.spawn.reset` | Direct command to delete a spawn point. |
| `/firstspawn` | — | `serveros.spawn.use` | Teleports directly to the first-join spawn. |
| `/setfirstspawn` | — | `serveros.spawn.set` | Sets first-join spawn at current location. |

---

## 12. Player GUI Commands (Phase 12)

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/menu` | `/server`, `/servermenu`, `/playergui`, `/hub` | `serveros.playergui.use` | Opens the 45-slot ServerOS Player Hub GUI. |
| `/menu debug` | — | `serveros.playergui.admin` | Dumps active module states and registered section counts. |
| `/menu reload` | — | `serveros.playergui.admin` | Hot-reloads `modules/player-gui.yml` from disk. |

---

## 13. Server Utilities Commands (Phase 13)

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/serverutils` | `/utils`, `/sutils` | `serveros.utilities.use` | Opens the 45-slot Server Utilities main administrative GUI hub. |
| `/time` | `/day`, `/night` | `serveros.utilities.time` | Sets, adds, or queries world time presets or raw tick values. |
| `/weather` | `/sun`, `/rain`, `/storm` | `serveros.utilities.weather` | Sets world weather condition and duration in seconds. |
| `/difficulty` | `/diff` | `serveros.utilities.difficulty` | Sets or queries target world difficulty. |
| `/gamerule` | `/gr` | `serveros.utilities.gamerule` | Modifies, queries, or opens GUI for typed game rules. |
| `/broadcast` | `/announce`, `/alert`, `/bc` | `serveros.utilities.broadcast` | Dispatches formatted global announcements with sound chimes. |
| `/maintenance` | `/maint`, `/lockdown` | `serveros.utilities.maintenance` | Manages server maintenance lockdown and whitelist bypass. |
| `/restartserver` | `/serverrestart`, `/shutdownserver`, `/cancelrestart` | `serveros.utilities.restart` | Schedules or cancels safe server restart with countdowns. |
| `/diagnostics` | `/diag`, `/serverdiagnostics` | `serveros.utilities.diagnostics` | Views real-time server health metrics and performance stats. |
| `/worldinfo` | `/winfo`, `/world` | `serveros.utilities.world` | Inspects detailed world environment metadata and dimensions. |
