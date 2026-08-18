# ServerOS — Phase 15 Security Audit Report

**Date**: 2026-08-18  
**Scope**: ServerOS Platform & 13 Feature Modules  
**Auditor**: Antigravity Automated Adversarial Suite  
**Branch**: `feature/adversarial-qa`  

---

## 1. Executive Summary

A comprehensive adversarial security audit was conducted against the entire ServerOS codebase. The audit targeted privilege escalation, authority bypasses, GUI item duplication and theft vectors, MiniMessage exploit tag injection, path traversal escapes, staff tool forgery, offline inventory race conditions, vanish privacy leakage, and maintenance bypass exploits.

---

## 2. Attack Vectors & Defensive Findings

### 2.1. Permission & Authority Hierarchy
- **Target**: `AuthorityResolver`, `DefaultAuthorityResolver`, `StaffAuthorityService`, `RankAuthorizationService`.
- **Classification**: `[AUTOMATED]` & `[INTEGRATION]`
- **Threat Scenario**: Low-weight staff acting on senior administrators; unprivileged players executing administrative moderation, rank, spawn, warp, or maintenance commands; malformed or overflow authority nodes (`serveros.authority.<N>`).
- **Defensive Mechanism**:
  - Exact precedence hierarchy: $\text{Console} \ (\infty) > \text{OP} \ (1000) > \max(\text{serveros.authority.}N) > \text{RankService weight} > 0$.
  - Strict inequality ($>$) enforcement for punitive and managerial actions.
  - Safe numerical regex matching (`^serveros\.authority\.(\d+)$`) clamping invalid or negative values to 0.
- **Verification Result**: **PASS** (10 dedicated tests).

### 2.2. GUI Anti-Exploit & Item Duplication Protection
- **Target**: `GuiListener`, `Gui`, `GuiButton`.
- **Classification**: `[REAL PAPER SERVER]` & `[INTEGRATION]`
- **Threat Scenario**: Players attempting shift-click, number-key hotbar swap, offhand swap (`F`), double-click collect, drop key (`Q`), or dragging items across custom inventory GUIs to duplicate or steal administrative display items.
- **Defensive Mechanism**:
  - `GuiListener` registers at `EventPriority.HIGHEST` with `ignoreCancelled = true`.
  - Unconditionally cancels all top inventory GUI slot clicks, bottom player inventory shift-clicks, hotbar swaps, offhand swaps, and drag actions.
- **Verification Result**: **PASS** (6 dedicated tests).

### 2.3. MiniMessage & Chat Injection Sanitization
- **Target**: `MessageSanitizer`, `ChatMessageSanitizer`, `MentionService`.
- **Classification**: `[AUTOMATED]` & `[INTEGRATION]`
- **Threat Scenario**: Hostile users injecting `<click:run_command:/op ...>`, `<hover:show_text:...>`, `<insertion:...>`, `<keybind:...>`, `<translatable:...>`, `<selector:...>`, `<nbt:...>`, or `<score:...>` tags into chat or broadcast messages.
- **Defensive Mechanism**:
  - `MessageSanitizer.stripDangerousTags` strips all clickable, hoverable, and translatable exploit tags.
  - Tag escaping for unprivileged senders with 100% security parity across chat and broadcasts.
  - Linear parsing performance capable of handling 100KB payloads in under 2ms.
- **Verification Result**: **PASS** (5 dedicated tests).

### 2.4. Storage Path Traversal & Key Sanitization
- **Target**: `YamlStorageProvider`, `JsonStorageProvider`, `ValidationUtils`.
- **Classification**: `[AUTOMATED]` & `[INTEGRATION]`
- **Threat Scenario**: Directory escape attempts using `../`, `..\`, `/etc/passwd`, `C:\Windows`, or null bytes `\0` in storage keys or categories.
- **Defensive Mechanism**:
  - `ValidationUtils.isValidStorageKey` validates keys against `^[a-zA-Z0-9_\-\.\s]+$` and rejects path traversal tokens.
  - Providers verify `file.getCanonicalPath().startsWith(baseDirectory.getCanonicalPath())` and fail closed.
- **Verification Result**: **PASS** (3 dedicated tests).

### 2.5. Staff Mode & Tool Security
- **Target**: `StaffInventoryService`, `StaffModeService`.
- **Classification**: `[INTEGRATION]` & `[AUTOMATED]`
- **Threat Scenario**: Forging staff tools, reusing old session items, or transferring tools to other players.
- **Defensive Mechanism**:
  - Tri-PDC stamp validation (`staff_tool_type`, `staff_session_uuid`, `staff_staff_uuid`).
  - Tools from terminated sessions or other staff members are rejected and confiscated.
- **Verification Result**: **PASS** (4 dedicated tests).

### 2.6. Vanish Privacy & Information Leaks
- **Target**: `VanishService`, `TablistService`, `ScoreboardService`.
- **Classification**: `[INTEGRATION]` & `[REAL PAPER SERVER]`
- **Threat Scenario**: Leaking vanished player counts through tablist headers, scoreboard player counts, chat mentions, or `/list`.
- **Defensive Mechanism**:
  - Four-layer vanish filter enforces `viewerAuthority >= vanishedAuthority` and `serveros.staff.vanish.see`.
  - Placeholders calculate visible player counts dynamically per viewer.
- **Verification Result**: **PASS** (4 dedicated tests).

### 2.7. Maintenance Pre-Login Hardening
- **Target**: `PlayerLoginListener`, `MaintenancePreLoginListener`.
- **Classification**: `[INTEGRATION]` & `[AUTOMATED]`
- **Threat Scenario**: Banned players using `serveros.utilities.maintenance.bypass` to circumvent active bans during maintenance mode.
- **Defensive Mechanism**:
  - Pre-login pipeline: Ban evaluation (`EventPriority.NORMAL`) precedes maintenance enforcement (`EventPriority.HIGH, ignoreCancelled = true`).
  - Active bans permanently mark connections `KICK_BANNED`, preventing maintenance bypass.
- **Verification Result**: **PASS** (4 dedicated tests).
