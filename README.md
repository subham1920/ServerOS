# ServerOS

**Modern, Modular Minecraft Server Administration & Quality of Life Platform**

[![Paper 26.2](https://img.shields.io/badge/Paper-26.2-blue.svg)](https://papermc.io)
[![Java 25](https://img.shields.io/badge/Java-25-orange.svg)](https://adoptium.net)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

## Overview

**ServerOS** is not just another Essentials clone. It is an all-in-one server operating system and administration platform engineered for modern Minecraft servers (**Paper 26.2** & **Spigot 26.2** running on **Java 25**).

ServerOS provides the rich functionality that server administrators typically need 10–20 separate plugins to obtain, packaged into a single, high-performance JAR with independently toggleable internal modules.

---

## Core Principles

- **Modular Monolith**: One plugin JAR containing decoupled modules with independent lifecycles.
- **Modern Standards**: Pure Adventure 5 / MiniMessage formatting, asynchronous non-blocking storage, zero legacy section `§` color codes.
- **Paper & Spigot Compatibility**: High-performance Paper integration with robust Spigot runtime compatibility.
- **Strict Thread Safety**: Server tick loops remain unblocked; all disk and heavy computations run asynchronously.
- **Granular Permissions**: Native LuckPerms 5.5 integration with internal Bukkit permission fallback.

---

## Platform Support & Requirements

| Component | Target Version |
|---|---|
| **Minecraft Java Edition** | 26.2 |
| **Paper API** | `26.2.build.112-stable` |
| **Spigot Compatibility** | 26.2 |
| **Java Development Kit** | Java 25 (LTS) |
| **Build System** | Gradle 9.x (Kotlin DSL) |

---

## Installation

1. Download the latest `ServerOS.jar` from [Modrinth](https://modrinth.com/plugin/serveros) or GitHub Releases.
2. Place the JAR into your server's `plugins/` directory.
3. Ensure your server runtime is running **Java 25** and **Paper 26.2** or **Spigot 26.2**.
4. Start the server to generate default configurations under `plugins/ServerOS/`.

---

## Configuration Files

ServerOS separates configuration into logical, maintainable files:

- [`config.yml`](src/main/resources/config.yml): Global settings, storage backend, bStats metrics, and debug flags.
- [`messages.yml`](src/main/resources/messages.yml): MiniMessage language templates and color themes.
- [`modules.yml`](src/main/resources/modules.yml): Independent module enable/disable switches.
- `modules/<module-id>.yml`: Dedicated configuration files for each enabled module.

---

## Core Commands

| Command | Permission | Description |
|---|---|---|
| `/serveros help` | `serveros.admin` | Displays the master command list. |
| `/serveros reload` | `serveros.reload` | Hot-reloads configuration files and active modules. |
| `/serveros version` | `serveros.info` | Displays version and platform details. |
| `/serveros modules` | `serveros.modules.manage` | Lists all modules and their lifecycle states. |
| `/serveros info` | `serveros.info` | Displays full system diagnostic information. |
| `/serveros debug` | `serveros.debug` | Toggles verbose diagnostic logging. |

---

## Building from Source

```bash
# Clone the repository
git clone https://github.com/ServerOS/ServerOS.git
cd ServerOS

# Build with Gradle wrapper (requires Java 25)
./gradlew clean build

# The output plugin JAR will be located at:
# build/libs/ServerOS-0.1.0-SNAPSHOT.jar
```

---

## License

ServerOS is open-source software licensed under the [MIT License](LICENSE).
