# Third-Party Integrations

ServerOS integrates dynamically with industry-standard server administration plugins.

---

## 1. LuckPerms Integration

- Detected automatically at startup.
- Uses official LuckPerms 5.5 Developer API.
- Provides high-performance permission checking, primary group resolution, and meta prefix/suffix extraction without reflection.
- If LuckPerms is absent, ServerOS gracefully falls back to `InternalPermissionProvider`.

---

## 2. Vault Integration

- Detected automatically at startup.
- Dynamically discovers registered `Economy`, `Permission`, and `Chat` service providers.
- Provides standard compatibility across economy and chat formats without making Vault a mandatory dependency.
