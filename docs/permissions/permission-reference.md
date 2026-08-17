# Permission Reference

---

## 1. Core Administration Permissions

| Node | Default | Description |
|---|---|---|
| `serveros.admin` | `op` | Full administrative control over ServerOS. |
| `serveros.reload` | `op` | Allows reloading ServerOS configuration. |
| `serveros.modules.manage` | `op` | Allows viewing and managing ServerOS modules. |
| `serveros.info` | `op` | Allows viewing ServerOS system diagnostic info. |
| `serveros.debug` | `op` | Allows toggling debug mode in console. |

---

## 2. Homes Permissions (Phase 1)

| Node | Default | Description |
|---|---|---|
| `serveros.homes.use` | `true` | Base permission bundle for player home actions. |
| `serveros.homes.teleport` | `true` | Allows teleporting to personal homes. |
| `serveros.homes.sethome` | `true` | Allows creating personal homes. |
| `serveros.homes.delete` | `true` | Allows deleting personal homes. |
| `serveros.homes.list` | `true` | Allows opening the graphical homes menu. |
| `serveros.homes.info` | `true` | Allows viewing home metadata and coordinates. |
| `serveros.homes.teleport.bypass-warmup` | `false` | Bypasses the teleport warmup delay. |
| `serveros.homes.limit.<N>` | `false` | Grants up to N homes (e.g. `limit.1`, `limit.5`, `limit.10`, `limit.20`, `limit.50`, `limit.100`). |
| `serveros.homes.unlimited` | `false` | Grants unlimited homes. |
| `serveros.homes.admin` | `op` | Administrative permission for all home actions. |

---

## 3. TPA Permissions (Phase 2)

| Node | Default | Description |
|---|---|---|
| `serveros.tpa.use` | `true` | Base permission bundle for TPA actions. |
| `serveros.tpa.send` | `true` | Allows sending `/tpa` requests. |
| `serveros.tpa.here` | `true` | Allows sending `/tpahere` requests. |
| `serveros.tpa.accept` | `true` | Allows accepting incoming requests (`/tpaccept`). |
| `serveros.tpa.deny` | `true` | Allows denying incoming requests (`/tpdeny`). |
| `serveros.tpa.cancel` | `true` | Allows cancelling outgoing requests (`/tpcancel`). |
| `serveros.tpa.toggle` | `true` | Allows toggling incoming requests (`/tptoggle`). |
| `serveros.tpa.bypass-warmup` | `false` | Bypasses the teleport warmup countdown. |
| `serveros.tpa.bypass-cooldown` | `false` | Bypasses spam and teleport arrival cooldowns. |
| `serveros.tpa.bypass-toggle` | `op` | Allows sending requests to players who disabled TPA. |
| `serveros.tpa.admin` | `op` | Full administrative permission for TPA management. |

---

## 4. Warps Permissions (Phase 3)

| Node | Default | Description |
|---|---|---|
| `serveros.warps.use` | `true` | Base permission bundle to view and use public warps. |
| `serveros.warps.teleport` | `true` | Allows teleporting to accessible warps. |
| `serveros.warps.list` | `true` | Allows opening the graphical warps menu. |
| `serveros.warps.info` | `true` | Allows viewing warp metadata. |
| `serveros.warps.create` | `op` | Allows creating new warps. |
| `serveros.warps.delete` | `op` | Allows deleting warps. |
| `serveros.warps.edit` | `op` | Allows editing warp properties in the GUI. |
| `serveros.warps.teleport.bypass-warmup` | `false` | Bypasses warp teleport warmup countdown. |
| `serveros.warps.teleport.bypass-cooldown` | `false` | Bypasses warp arrival cooldowns. |
| `serveros.warps.unlimited` | `false` | Grants unlimited warp creation. |
| `serveros.warps.admin` | `op` | Administrative permission for full warp management. |

---

## 5. Player Management Permissions (Phase 4)

| Node | Default | Description |
|---|---|---|
| `serveros.players.use` | `true` | Allows viewing own profile info. |
| `serveros.players.list` | `op` | Allows viewing player list GUI. |
| `serveros.players.info` | `op` | Allows viewing other players' profiles. |
| `serveros.players.info.ip` | `op` | Allows viewing IP addresses in profile views. |
| `serveros.players.punish` | `op` | Allows opening the visual punishment wizard. |
| `serveros.players.ban` | `op` | Allows permanently banning players. |
| `serveros.players.tempban` | `op` | Allows temporarily banning players. |
| `serveros.players.unban` | `op` | Allows unbanning players. |
| `serveros.players.mute` | `op` | Allows permanently muting players. |
| `serveros.players.tempmute` | `op` | Allows temporarily muting players. |
| `serveros.players.unmute` | `op` | Allows unmuting players. |
| `serveros.players.kick` | `op` | Allows kicking players. |
| `serveros.players.warn` | `op` | Allows issuing and viewing warnings. |
| `serveros.players.history` | `op` | Allows viewing punishment history. |
| `serveros.players.freeze` | `op` | Allows freezing and unfreezing players. |
| `serveros.players.heal` | `op` | Allows healing players. |
| `serveros.players.feed` | `op` | Allows feeding players. |
| `serveros.players.fly` | `op` | Allows flight toggling. |
| `serveros.players.god` | `op` | Allows godmode toggling. |
| `serveros.players.speed` | `op` | Allows setting walk/fly speed. |
| `serveros.players.bypass.freeze` | `op` | Immune to being frozen. |
| `serveros.players.bypass.mute` | `op` | Immune to being muted. |
| `serveros.players.bypass.ban` | `op` | Immune to being banned. |
| `serveros.authority.<N>` | `false` | Fallback numeric staff authority level (1..1000). |
| `serveros.players.admin` | `op` | Master administration permission for all player operations. |

---

## 6. Inventory Permissions (Phase 5)

| Node | Default | Description |
|---|---|---|
| `serveros.inventory.use` | `true` | Allows viewing own inventory diagnostics. |
| `serveros.inventory.view` | `op` | Allows viewing online player main inventory. |
| `serveros.inventory.edit` | `op` | Allows modifying online player main inventory. |
| `serveros.inventory.take` | `op` | Allows taking items from player inventory. |
| `serveros.inventory.place` | `op` | Allows placing items into player inventory. |
| `serveros.inventory.clear` | `op` | Allows clearing player inventory via GUI. |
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

## 7. Staff Mode Permissions (Phase 6)

| Node | Default | Description |
|---|---|---|
| `serveros.staff.use` | `op` | Base permission to access Staff Mode features and tools. |
| `serveros.staff.mode` | `op` | Allows entering and exiting Staff Mode (`/staff`). |
| `serveros.staff.vanish` | `op` | Allows toggling vanish state (`/vanish`). |
| `serveros.staff.vanish.see` | `op` | Allows seeing vanished staff of equal or lower authority. |
| `serveros.staff.chat` | `op` | Allows sending and receiving staff chat messages (`/staffchat`, `/sc`). |
| `serveros.staff.spectate` | `op` | Allows spectating player first-person perspectives (`/spectate`). |
| `serveros.staff.teleport` | `op` | Allows using staff teleportation tools. |
| `serveros.staff.teleport.random` | `op` | Allows random player teleportation. |
| `serveros.staff.freeze` | `op` | Allows freezing players with the staff freeze tool. |
| `serveros.staff.inventory` | `op` | Allows inspecting player inventories from staff tools. |
| `serveros.staff.players` | `op` | Allows opening the player browser from staff tools. |
| `serveros.staff.notifications` | `op` | Allows receiving staff alert notifications. |
| `serveros.staff.settings` | `op` | Allows configuring staff settings and preferences. |
| `serveros.staff.admin` | `op` | Master administration permission for all Staff Mode operations. |

---

## 8. Ranks & Permissions (Phase 7)

| Node | Default | Description |
|---|---|---|
| `serveros.ranks.use` | `op` | Allows opening the Ranks GUI (`/ranks`). |
| `serveros.ranks.view` | `true` | Allows viewing rank information and player ranks (`/rank`, `/rankinfo`). |
| `serveros.ranks.create` | `op` | Allows creating new ranks. |
| `serveros.ranks.edit` | `op` | Allows editing rank attributes, display names, and colors. |
| `serveros.ranks.delete` | `op` | Allows deleting ranks and migrating members. |
| `serveros.ranks.assign` | `op` | Allows assigning ranks to players permanently or temporarily (`/setrank`). |
| `serveros.ranks.remove` | `op` | Allows removing rank assignments from players (`/delrank`). |
| `serveros.ranks.permissions.view` | `op` | Allows inspecting permissions of ranks and players (`/permissions`). |
| `serveros.ranks.permissions.edit` | `op` | Allows modifying permission nodes on ranks and players (`/permission`). |
| `serveros.ranks.inheritance.view` | `op` | Allows viewing rank inheritance hierarchies. |
| `serveros.ranks.inheritance.edit` | `op` | Allows modifying rank inheritance trees. |
| `serveros.ranks.bypass-hierarchy` | `op` | Allows bypassing staff hierarchy restrictions for rank administration. |
| `serveros.ranks.admin` | `op` | Master administration permission for all Rank operations. |

---

## 9. Tablist Permissions (Phase 8)

| Node | Default | Description |
|---|---|---|
| `serveros.tablist.use` | `op` | Allows opening the Tablist settings GUI (`/tablist`). |
| `serveros.tablist.admin` | `op` | Allows reloading and debugging Tablist (`/tablist reload`, `/tablist debug`). |
| `serveros.tablist.preview` | `op` | Allows previewing Tablist header/footer formatting (`/tablist preview`). |
| `serveros.tablist.bypass` | `op` | Bypasses Tablist visibility restrictions. |
| `serveros.tablist.all` | `op` | Master administration wildcard permission for all Tablist features. |

---

## 10. Scoreboard Permissions (Phase 9)

| Node | Default | Description |
|---|---|---|
| `serveros.scoreboard.use` | `true` | Allows viewing the default sidebar scoreboard. |
| `serveros.scoreboard.toggle` | `true` | Allows toggling personal sidebar scoreboard visibility (`/sb toggle`). |
| `serveros.scoreboard.admin` | `op` | Master administration permission for the Scoreboard module (`/sb reload`, `/sb debug`). |
| `serveros.scoreboard.preview` | `op` | Allows previewing Scoreboard templates (`/sb preview`). |
| `serveros.scoreboard.template.staff` | `op` | Access to the staff sidebar scoreboard template. |
| `serveros.scoreboard.all` | `op` | Master administration wildcard permission for all Scoreboard features. |

---

## 11. Chat Permissions (Phase 10)

| Node | Default | Description |
|---|---|---|
| `serveros.chat.use` | `true` | Allows chatting in public chat and using `/chat`, `/channel`, `/global`. |
| `serveros.chat.color` | `op` | Allows using color tags (`<red>`, `<#ffaa00>`, `&a`) in chat messages. |
| `serveros.chat.format` | `op` | Allows using formatting styles (`<bold>`, `<gradient>`, etc.) in chat messages. |
| `serveros.chat.format.all` | `op` | Allows full unconstrained MiniMessage tags in chat messages. |
| `serveros.chat.mentions` | `true` | Allows mentioning online players with `@Username`. |
| `serveros.chat.ignore` | `true` | Allows ignoring and unignoring players (`/ignore`, `/unignore`, `/ignorelist`). |
| `serveros.chat.local` | `true` | Allows chatting in Local proximity chat (`/local`). |
| `serveros.chat.spy` | `op` | Allows spying on local proximity chat with a `[SPY]` prefix. |
| `serveros.chat.spam.bypass` | `op` | Bypasses anti-spam rate limits, repeated message checks, and caps filters. |
| `serveros.chat.admin` | `op` | Master administration permission for the Chat module (`/chat reload`, `/chat clear`). |
| `serveros.chat.all` | `op` | Master administration wildcard permission for all Chat features. |

---

## 12. Spawn Permissions (Phase 11)

| Node | Default | Description |
|---|---|---|
| `serveros.spawn.use` | `true` | Allows teleporting to spawn via `/spawn` and `/firstspawn`. |
| `serveros.spawn.info` | `true` | Allows viewing spawn info via `/spawn info` GUI. |
| `serveros.spawn.gui` | `op` | Allows opening the administrative `/spawn gui` menu. |
| `serveros.spawn.set` | `op` | Allows setting spawn points (`/setspawn`, `/spawn set`). |
| `serveros.spawn.reset` | `op` | Allows deleting spawn points (`/delspawn`, `/spawn reset`). |
| `serveros.spawn.reload` | `op` | Allows reloading spawn module configuration and caches. |
| `serveros.spawn.teleport.bypass-warmup` | `false` | Bypasses the spawn teleport warmup countdown. |
| `serveros.spawn.teleport.bypass-cooldown` | `false` | Bypasses the spawn teleport arrival cooldown. |
| `serveros.spawn.protection.bypass` | `op` | Bypasses spawn radius build/place/PvP restrictions. |
| `serveros.spawn.admin` | `op` | Master administration permission for all Spawn features. |

---

## 13. Player GUI Permissions (Phase 12)

| Node | Default | Description |
|---|---|---|
| `serveros.playergui.use` | `true` | Allows opening the main ServerOS Player Hub menu (`/menu`). |
| `serveros.playergui.admin` | `op` | Master administration permission for debugging and reloading the Player GUI module (`/menu debug`, `/menu reload`). |

---

## 14. Server Utilities Permissions (Phase 13)

| Node | Default | Description |
|---|---|---|
| `serveros.utilities.use` | `op` | Allows opening the Server Utilities admin GUI hub (`/serverutils`). |
| `serveros.utilities.time` | `op` | Allows setting or querying world time presets and ticks (`/time`, `/day`, `/night`). |
| `serveros.utilities.time.admin` | `op` | Allows administrative time modifications across any world. |
| `serveros.utilities.weather` | `op` | Allows changing or querying world weather conditions (`/weather`, `/sun`, `/rain`, `/storm`). |
| `serveros.utilities.weather.admin` | `op` | Allows administrative weather modifications across any world. |
| `serveros.utilities.difficulty` | `op` | Allows changing or querying world difficulty (`/difficulty`). |
| `serveros.utilities.gamerule` | `op` | Allows inspecting, toggling, or editing typed game rules (`/gamerule`). |
| `serveros.utilities.broadcast` | `op` | Allows dispatching global broadcast announcements (`/broadcast`). |
| `serveros.utilities.broadcast.formatting.all` | `op` | Allows interactive click/hover tags in broadcast announcements. |
| `serveros.utilities.maintenance` | `op` | Allows viewing and toggling server maintenance mode (`/maintenance`). |
| `serveros.utilities.maintenance.bypass` | `op` | Allows bypassing maintenance mode during pre-login. |
| `serveros.utilities.restart` | `op` | Allows scheduling, postponing, or cancelling server restarts (`/restartserver`). |
| `serveros.utilities.shutdown` | `op` | Allows executing direct server shutdowns (`/shutdownserver`). |
| `serveros.utilities.diagnostics` | `op` | Allows viewing system metrics, memory, and entity counts (`/diagnostics`). |
| `serveros.utilities.world` | `op` | Allows inspecting world environment and coordinate info (`/worldinfo`). |
| `serveros.utilities.world.seed` | `op` | Allows viewing the world generation seed in `/worldinfo`. |
| `serveros.utilities.all` | `op` | Master administration wildcard permission for all Server Utilities features. |
