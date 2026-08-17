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

## Git Workflow

1. Fork the repository.
2. Create a feature branch: `git checkout -b feature/<feature-name>`.
3. Follow conventional commit messages:
   - `feat(module): add new capability`
   - `fix(core): resolve edge case`
   - `docs(api): update documentation`
   - `test(storage): add provider test`
4. Run `./gradlew clean build` to verify tests pass and code compiles without warnings.
5. Submit a pull request against the `main` branch.

---

## Reporting Issues

When reporting bugs or feature requests on GitHub Issues:
- Include ServerOS version (`/serveros version`).
- Include server brand and exact version (`/version`).
- Include relevant server logs and stacktraces.
- Describe the exact steps to reproduce the issue.
