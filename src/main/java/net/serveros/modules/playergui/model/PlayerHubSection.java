package net.serveros.modules.playergui.model;

import net.serveros.core.gui.GuiContext;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Domain record representing an extensible section or button in the ServerOS Player Hub.
 *
 * @param id                 Unique section identifier
 * @param slot               Inventory slot index (0..44 for 5-row GUI)
 * @param defaultMaterial    Fallback icon material
 * @param titleKey           MiniMessage title / display name
 * @param descriptionLines   List of MiniMessage description lore lines
 * @param requiredPermission Optional required permission node (null if unrestricted)
 * @param requiredModuleId   Optional required module identifier (e.g. "homes", "warps")
 * @param onClick            Action handler executed when clicked on the main server thread
 */
public record PlayerHubSection(
        String id,
        int slot,
        Material defaultMaterial,
        String titleKey,
        List<String> descriptionLines,
        String requiredPermission,
        String requiredModuleId,
        Consumer<GuiContext> onClick
) {
    public PlayerHubSection {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(defaultMaterial, "defaultMaterial cannot be null");
        titleKey = (titleKey == null || titleKey.isBlank()) ? id : titleKey;
        descriptionLines = descriptionLines == null ? List.of() : List.copyOf(descriptionLines);
    }
}
