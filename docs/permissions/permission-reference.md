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

## 2. Homes Permissions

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
| `serveros.homes.admin.view` | `op` | Allows viewing other players' homes. |
| `serveros.homes.admin.teleport` | `op` | Allows teleporting to other players' homes. |
| `serveros.homes.admin.set` | `op` | Allows creating homes for other players. |
| `serveros.homes.admin.delete` | `op` | Allows deleting other players' homes. |
