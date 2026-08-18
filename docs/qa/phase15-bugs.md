# ServerOS — Phase 15 Discovered & Resolved Issues Log

**Date**: 2026-08-18  
**Branch**: `feature/adversarial-qa`  

---

## 1. Issue Summary Matrix

| Bug ID | Severity | Module | Verification Class | Reproduction Mode | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **BUG-P15-001** | `MEDIUM` | `staff` | `INTEGRATION` | `automated` | `RESOLVED` |
| **BUG-P15-002** | `LOW` | `tablist` | `INTEGRATION` | `automated` | `RESOLVED` |

---

## 2. Issue Details & Remediations

### BUG-P15-001: StaffInventoryService NamespacedKey Constructor Crash Outside Live Plugin Classloader
- **Severity**: `MEDIUM`
- **Module**: `StaffModule` (`StaffInventoryService`)
- **Verification Class**: `[INTEGRATION]`
- **Reproduction Mode**: `automated`
- **Reproduction**: When creating `StaffInventoryService` during unit tests or mock scenarios where `plugin.getName()` is evaluated by Bukkit `NamespacedKey(Plugin, String)`, an exception occurred if the plugin instance did not have an active plugin descriptor.
- **Expected**: `StaffInventoryService` should initialize PDC keys safely using the standardized `"serveros"` namespace fallback.
- **Actual**: Required active Bukkit plugin descriptor.
- **Root Cause**: `new NamespacedKey(plugin, "staff_tool_type")` invoked Bukkit plugin reflection instead of string namespace constructor.
- **Fix**: Updated `StaffInventoryService` constructor to safely evaluate `(plugin.getName() != null) ? plugin.getName().toLowerCase() : "serveros"` and use `new NamespacedKey(namespace, key)`.
- **Regression Test**: `net.serveros.security.StaffToolSpoofSecurityTest` (`testNullOrAirItemSafe`, `testNormalItemNotRecognizedAsTool`).
- **Status**: `RESOLVED`

---

### BUG-P15-002: Tablist Concurrency Stress Latch Timeout Under Heavy Test Load
- **Severity**: `LOW`
- **Module**: `TablistModule` (`TablistConcurrencyTest`)
- **Verification Class**: `[INTEGRATION]`
- **Reproduction Mode**: `automated`
- **Reproduction**: Under heavily throttled or multi-suite test runners executing 8,000 asynchronous player updates and invalidations, a 10-second latch await occasionally timed out.
- **Expected**: High-concurrency test suites should allow adequate headroom (30s) for extensive multithreaded test completion.
- **Actual**: 10-second timeout was tight under full build test rerun.
- **Fix**: Adjusted latch timeout to 30 seconds.
- **Regression Test**: `net.serveros.modules.tablist.integration.TablistConcurrencyTest`.
- **Status**: `RESOLVED`
