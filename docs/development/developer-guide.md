# Developer Guide

---

## 1. Project Requirements

- **JDK**: Java 25 (LTS)
- **Gradle**: 9.x (Kotlin DSL)
- **Target Server**: Paper 26.2 / Spigot 26.2

---

## 2. Creating a Module (Phases 1–13)

To create a new ServerOS module:
1. Extend `AbstractModule` and declare metadata:
   ```java
   public class HomesModule extends AbstractModule {
       public HomesModule(ServerOSPlugin plugin) {
           super(plugin, ModuleMetadata.builder("homes", "Homes")
               .description("Allows players to set and teleport to personal homes.")
               .build());
       }

       @Override
       public void onEnable() {
           registerListener(new HomeListener(this));
       }
   }
   ```
2. Register the module inside `ServerOSPlugin.onLoad()` or `onEnable()`.
3. Add module toggle in `src/main/resources/modules.yml`.

---

## 3. Running Verification Suite

```bash
./gradlew clean test check build
```
