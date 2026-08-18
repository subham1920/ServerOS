package net.serveros.modules.staff.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.serveros.ServerOSPlugin;
import net.serveros.modules.staff.model.StaffSession;
import net.serveros.modules.staff.model.StaffToolType;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Service managing PDC-stamped staff tools and exact survival inventory preservation.
 */
public class StaffInventoryService {

    private final ServerOSPlugin plugin;
    private final NamespacedKey toolTypeKey;
    private final NamespacedKey sessionUuidKey;
    private final NamespacedKey staffUuidKey;

    public StaffInventoryService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        String namespace = (plugin.getName() != null) ? plugin.getName().toLowerCase(java.util.Locale.ROOT) : "serveros";
        this.toolTypeKey = new NamespacedKey(namespace, "staff_tool_type");
        this.sessionUuidKey = new NamespacedKey(namespace, "staff_session_uuid");
        this.staffUuidKey = new NamespacedKey(namespace, "staff_staff_uuid");
    }

    public ItemStack createStaffTool(StaffToolType toolType, UUID staffUuid, UUID sessionUuid) {
        ItemStack item = new ItemStack(toolType.getDefaultMaterial());
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(toolType.getDisplayName(), NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));

            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("ServerOS Staff Tool", NamedTextColor.DARK_AQUA).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Session: " + sessionUuid.toString().substring(0, 8), NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);

            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(toolTypeKey, PersistentDataType.STRING, toolType.name());
            pdc.set(sessionUuidKey, PersistentDataType.STRING, sessionUuid.toString());
            pdc.set(staffUuidKey, PersistentDataType.STRING, staffUuid.toString());

            item.setItemMeta(meta);
        }
        return item;
    }

    public boolean isStaffTool(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        return meta.getPersistentDataContainer().has(toolTypeKey, PersistentDataType.STRING);
    }

    public StaffToolType getToolType(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        String typeName = meta.getPersistentDataContainer().get(toolTypeKey, PersistentDataType.STRING);
        if (typeName == null) return null;
        try {
            return StaffToolType.valueOf(typeName);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean isValidToolForSession(ItemStack item, UUID staffUuid, UUID currentSessionUuid) {
        if (item == null || !item.hasItemMeta() || currentSessionUuid == null || staffUuid == null) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String sessionStr = pdc.get(sessionUuidKey, PersistentDataType.STRING);
        String staffStr = pdc.get(staffUuidKey, PersistentDataType.STRING);

        return currentSessionUuid.toString().equalsIgnoreCase(sessionStr) &&
                staffUuid.toString().equalsIgnoreCase(staffStr);
    }

    public void equipStaffHotbar(Player staff, UUID sessionUuid) {
        PlayerInventory inv = staff.getInventory();
        for (StaffToolType toolType : StaffToolType.values()) {
            if (staff.hasPermission(toolType.getPermission())) {
                ItemStack tool = createStaffTool(toolType, staff.getUniqueId(), sessionUuid);
                inv.setItem(toolType.getDefaultSlot(), tool);
            }
        }
    }

    public void removeSessionTools(Player staff, UUID sessionUuid) {
        if (sessionUuid == null) return;
        PlayerInventory inv = staff.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (item != null && item.hasItemMeta()) {
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    String sessionStr = meta.getPersistentDataContainer().get(sessionUuidKey, PersistentDataType.STRING);
                    if (sessionUuid.toString().equalsIgnoreCase(sessionStr)) {
                        inv.setItem(i, null);
                    }
                }
            }
        }
    }

    public byte[] serializeMainInventory(Player player) {
        ItemStack[] items = new ItemStack[36];
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < 36; i++) {
            items[i] = inv.getItem(i);
        }
        return ItemStack.serializeItemsAsBytes(items);
    }

    public byte[] serializeArmor(Player player) {
        return ItemStack.serializeItemsAsBytes(player.getInventory().getArmorContents());
    }

    public byte[] serializeOffhand(Player player) {
        ItemStack offhand = player.getInventory().getItemInOffHand();
        if (offhand == null || offhand.getType().isAir()) {
            return new byte[0];
        }
        return offhand.serializeAsBytes();
    }

    public void restoreSurvivalInventory(Player player, StaffSession session) {
        PlayerInventory inv = player.getInventory();

        // 1. Restore main items
        ItemStack[] mainItems = session.getMainItems();
        for (int i = 0; i < Math.min(36, mainItems.length); i++) {
            inv.setItem(i, mainItems[i]);
        }

        // 2. Restore armor
        ItemStack[] armor = session.getArmorItems();
        if (armor != null && armor.length == 4) {
            inv.setHelmet(armor[0]);
            inv.setChestplate(armor[1]);
            inv.setLeggings(armor[2]);
            inv.setBoots(armor[3]);
        }

        // 3. Restore offhand
        inv.setItemInOffHand(session.getOffhandItem());
    }
}
