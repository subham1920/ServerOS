# Configuration Guide

ServerOS uses a modular YAML configuration architecture located in `plugins/ServerOS/`.

---

## Configuration Files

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

general:
  no-permission: "<red>You do not have permission to execute this command.</red>"
  command-cooldown: "<red>Please wait <yellow><seconds></yellow>s before using this command again.</red>"
```

### `modules.yml`
Allows administrators to toggle any module on or off independently:
```yaml
modules:
  homes:
    enabled: false
  tpa:
    enabled: false
  warps:
    enabled: false
```

---

## Hot Reloading

Run `/serveros reload` to hot-reload configuration files and notify active modules.
