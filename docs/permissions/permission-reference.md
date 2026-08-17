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
