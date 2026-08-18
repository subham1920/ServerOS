# Contributing to ServerOS

Thank you for your interest in contributing to ServerOS!

---

## Development Standards

1. **Target Platforms**: Paper 26.2 and Spigot 26.2.
2. **Java Version**: Java 25.
3. **Build Tool**: Gradle 9.x (Kotlin DSL).
4. **Code Quality**:
   - Avoid legacy section `§` color formatting; use Adventure MiniMessage components.
   - Never perform synchronous database or file I/O operations on the main server thread.
   - Maintain granular permissions for every new command and feature.
   - Validate all player input and enforce path traversal checks.

---

## Git Workflow & Branch Policy

1. **Canonical Branch**: `main` is the single canonical development and release branch.
2. **Short-Lived Branches**: All work must be conducted on temporary branches following standard prefixes:
   - `feature/<name>` for new features or modules
   - `fix/<name>` for bug fixes and patches
   - `security/<name>` for vulnerability remediations
   - `perf/<name>` for optimizations and benchmarks
3. **Commit Standards**: Follow conventional commits (`feat:`, `fix:`, `chore:`, `test:`, `docs:`, `refactor:`). Direct unverified commits to `main` are prohibited.
4. **Mandatory Pre-Merge Verification**:
   ```bash
   ./gradlew clean test check build
   git diff --check
   ```
5. **Merge Strategy**: Fast-forward or clean squashed PR merges back into `main`. Temporary branches must be deleted upon completion.

---

## Reporting Issues

When reporting bugs or feature requests on GitHub Issues:
- Include ServerOS version (`/serveros version`).
- Include server brand and exact version (`/version`).
- Include relevant server logs and stacktraces.
- Describe the exact steps to reproduce the issue.
